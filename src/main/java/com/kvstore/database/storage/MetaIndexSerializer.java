
package com.kvstore.database.storage;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class MetaIndexSerializer {

    private final MetaIndexCodec codec;

    public MetaIndexSerializer() {
        this.codec = new MetaIndexCodec();
    }

    public byte[] encode(MetaIndex metaIndex) {

        if (metaIndex == null) {
            throw new IllegalArgumentException("MetaIndex cannot be null");
        }

        if (metaIndex.getState() != MetaIndexState.SEALED) {
            throw new IllegalStateException(
                    "MetaIndex must be sealed before encoding"
            );
        }

        Map<String, byte[]> entries = metaIndex.getMetaIndex();

        int totalSize = Integer.BYTES;

        // First traversal: calculate the complete serialized size.
        for (Map.Entry<String, byte[]> entry : entries.entrySet()) {

            int keySize = entry.getKey()
                    .getBytes(StandardCharsets.UTF_8).length;

            int entrySize = Math.addExact(
                    Long.BYTES * 2,
                    keySize
            );

            totalSize = Math.addExact(
                    totalSize,
                    Math.addExact(Integer.BYTES, entrySize)
            );
        }

        // Allocate the final buffer exactly once.
        ByteBuffer buffer = ByteBuffer.allocate(totalSize);

        // Write the number of metadata entries.
        buffer.putInt(entries.size());

        // Second traversal: encode and write each entry.
        for (Map.Entry<String, byte[]> entry : entries.entrySet()) {

            MetaIndexCodec.DecodedEntry decodedEntry =
                    null;

            byte[] keyBytes = entry.getKey()
                    .getBytes(StandardCharsets.UTF_8);

            byte[] encodedEntry = codec.encodeEntry(
                    entry.getKey(),
                    decodeHandle(entry.getValue())
            );

            buffer.putInt(encodedEntry.length);
            buffer.put(encodedEntry);
        }

        return buffer.array();
    }

    public MetaIndex decode(byte[] data) {

        if (data == null) {
            throw new IllegalArgumentException("Data cannot be null");
        }

        if (data.length < Integer.BYTES) {
            throw new IllegalArgumentException("Invalid MetaIndex data");
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);

        int entryCount = buffer.getInt();

        if (entryCount < 0) {
            throw new IllegalArgumentException("Invalid entry count");
        }

        MetaIndex metaIndex = new MetaIndex();

        for (int i = 0; i < entryCount; i++) {

            if (buffer.remaining() < Integer.BYTES) {
                throw new IllegalArgumentException("Missing entry length");
            }

            int entryLength = buffer.getInt();

            if (entryLength < Long.BYTES * 2 + 1 ||
                    entryLength > buffer.remaining()) {
                throw new IllegalArgumentException("Invalid entry length");
            }

            byte[] encodedEntry = new byte[entryLength];
            buffer.get(encodedEntry);

            MetaIndexCodec.DecodedEntry decodedEntry =
                    codec.decodeEntry(encodedEntry);

            byte[] encodedHandle = encodeHandle(decodedEntry.handle());

            metaIndex.addEntry(
                    decodedEntry.key(),
                    encodedHandle
            );
        }

        if (buffer.hasRemaining()) {
            throw new IllegalArgumentException("Unexpected trailing data");
        }

        metaIndex.seal();

        return metaIndex;
    }

    private BlockHandle decodeHandle(byte[] encodedHandle) {
        if (encodedHandle == null || encodedHandle.length != Long.BYTES * 2) {
            throw new IllegalArgumentException("Invalid BlockHandle data");
        }

        ByteBuffer buffer = ByteBuffer.wrap(encodedHandle);

        return new BlockHandle(
                buffer.getLong(),
                buffer.getLong()
        );
    }

    private byte[] encodeHandle(BlockHandle handle) {
        ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES * 2);

        buffer.putLong(handle.getOffset());
        buffer.putLong(handle.getSize());

        return buffer.array();
    }
}
