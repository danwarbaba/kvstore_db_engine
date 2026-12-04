
package com.kvstore.database.storage;

import java.nio.ByteBuffer;

public final class IndexBlockCodec {

    public byte[] encodeEntry(
            byte[] key,
            int dataBlockId,
            BlockHandle handle) {

        if (key == null || handle == null) {
            throw new NullPointerException("Entry fields cannot be null");
        }

        if (key.length == 0 || dataBlockId < 0) {
            throw new IllegalArgumentException("Invalid entry fields");
        }

        int totalSize = Math.addExact(
                Integer.BYTES + Long.BYTES * 2,
                key.length
        );

        ByteBuffer buffer = ByteBuffer.allocate(totalSize);

        buffer.putInt(dataBlockId);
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

        if (totalLength < 21) {
            throw new IllegalArgumentException("Invalid entry size");
        }

        ByteBuffer buffer = ByteBuffer.wrap(encoded);

        int dataBlockId = buffer.getInt();
        long offset = buffer.getLong();
        long size = buffer.getLong();

        if(dataBlockId < 0) {
            throw new IllegalArgumentException("Invalid DataBlock ID");
        }

        int keyLength = totalLength - Integer.BYTES - Long.BYTES * 2;

        byte[] key = new byte[keyLength];
        buffer.get(key);

        BlockHandle handle = new BlockHandle(offset, size);

        return new DecodedEntry(key, dataBlockId, handle);
    }

    public record DecodedEntry(
            byte[] key,
            int dataBlockId,
            BlockHandle handle) {
    }
}
