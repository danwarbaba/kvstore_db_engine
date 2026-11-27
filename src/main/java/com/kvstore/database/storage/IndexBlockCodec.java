
package com.kvstore.database.storage;

import java.nio.ByteBuffer;

public final class IndexBlockCodec {

    public byte[] encodeEntry(
            byte[] key,
            BlockHandle handle) {

        if (key == null || handle == null) {
            throw new NullPointerException("Entry fields cannot be null");
        }

        if (key.length == 0) {
            throw new IllegalArgumentException("Key is empty");
        }

        int totalSize = Math.addExact(
                Long.BYTES * 2,
                key.length
        );

        ByteBuffer buffer = ByteBuffer.allocate(totalSize);

        buffer.putLong(handle.getOffset());
        buffer.putLong(handle.getSize());
        buffer.put(key);

        return buffer.array();
    }

    public DecodedEntry decodeEntry(byte[] encoded) {

        if (encoded == null) {
            throw new NullPointerException("Encoded data is null");
        }

        int totalLength = encoded.length;

        if (totalLength < 17) {
            throw new IllegalArgumentException("Invalid entry size");
        }

        ByteBuffer buffer = ByteBuffer.wrap(encoded);

        long offset = buffer.getLong();
        long size = buffer.getLong();

        int keyLength = totalLength - Long.BYTES * 2;

        byte[] key = new byte[keyLength];
        buffer.get(key);

        BlockHandle handle = new BlockHandle(offset, size);

        return new DecodedEntry(key, handle);
    }

    public record DecodedEntry(
            byte[] key,
            BlockHandle handle) {
    }
}
