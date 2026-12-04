
package com.kvstore.database.storage;

import java.nio.ByteBuffer;
import java.util.Map;
import java.util.NavigableMap;

public final class IndexBlockSerializer {

    private final IndexBlockCodec codec;


    public IndexBlockSerializer() {
        this.codec = new IndexBlockCodec();
    }

    public byte[] encode(IndexBlock indexBlock) {

        if (indexBlock == null) {
            throw new IllegalArgumentException("IndexBlock cannot be null");
        }

        if (indexBlock.getState() != IndexBlockState.SEALED) {
            throw new IllegalStateException("IndexBlock must be sealed before encoding");
        }

        NavigableMap<byte[], Map.Entry<Integer, BlockHandle>> entries = indexBlock.getEntries();

        int totalSize = Integer.BYTES;

        // First traversal: calculate the complete serialized size.
        for (Map.Entry<byte[], Map.Entry<Integer, BlockHandle>> entry : entries.entrySet()) {

            int entrySize = Math.addExact(
                    Integer.BYTES + Long.BYTES * 2,
                    entry.getKey().length
            );

            totalSize = Math.addExact(
                    totalSize,
                    Math.addExact(Integer.BYTES, entrySize)
            );
        }

        // Allocate the final buffer exactly once.
        ByteBuffer buffer = ByteBuffer.allocate(totalSize);

        // Write the number of index entries.
        buffer.putInt(entries.size());

        // Second traversal: encode and write each entry.
        for (Map.Entry<byte[], Map.Entry<Integer, BlockHandle>> entry : entries.entrySet()) {

            byte[] encodedEntry = codec.encodeEntry(
                    entry.getKey(),
                    entry.getValue().getKey(),
                    entry.getValue().getValue()
            );

            buffer.putInt(encodedEntry.length);
            buffer.put(encodedEntry);
        }

        return buffer.array();
    }

    public IndexBlock decode(byte[] data) {

        if (data == null) {
            throw new IllegalArgumentException("Data cannot be null");
        }

        if (data.length < Integer.BYTES) {
            throw new IllegalArgumentException("Invalid IndexBlock data");
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);

        int entryCount = buffer.getInt();

        if (entryCount < 0) {
            throw new IllegalArgumentException("Invalid entry count");
        }

        IndexBlock indexBlock = new IndexBlock();

        for (int i=0;i<entryCount;i++) {

            if(buffer.remaining()<Integer.BYTES) {
                throw new IllegalArgumentException("Missing entry length");
            }

            int entryLength=buffer.getInt();

            if (entryLength<Integer.BYTES+Long.BYTES * 2 + 1 ||
                    entryLength > buffer.remaining()) {
                throw new IllegalArgumentException("Invalid entry length");
            }

            byte[] encodedEntry = new byte[entryLength];
            buffer.get(encodedEntry);

            IndexBlockCodec.DecodedEntry decodedEntry =
                    codec.decodeEntry(encodedEntry);

            indexBlock.add(
                    decodedEntry.key(),
                    decodedEntry.dataBlockId(),
                    decodedEntry.handle()
            );
        }

        if (buffer.hasRemaining()) {
            throw new IllegalArgumentException("Unexpected trailing data");
        }

        indexBlock.seal();

        return indexBlock;
    }
}
