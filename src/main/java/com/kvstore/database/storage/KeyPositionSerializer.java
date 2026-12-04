package com.kvstore.database.storage;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

public final class KeyPositionSerializer {
    public byte[] encode(Map<ByteArrayKey, RecordPosition> keyPosition) {
        if (keyPosition == null) {
            throw new IllegalArgumentException("KeyPosition cannot be null");
        }
        int totalSize = Integer.BYTES;
        for (Map.Entry<ByteArrayKey, RecordPosition> entry : keyPosition.entrySet()) {
            int entrySize = Math.addExact(Integer.BYTES, Math.addExact(entry.getKey().getKey().length, Long.BYTES * 2));
            totalSize = Math.addExact(totalSize, entrySize);
        }
        ByteBuffer buffer = ByteBuffer.allocate(totalSize);
        buffer.putInt(keyPosition.size());
        for (Map.Entry<ByteArrayKey, RecordPosition> entry : keyPosition.entrySet()) {
            byte[] key = entry.getKey().getKey();
            RecordPosition position = entry.getValue();
            buffer.putInt(key.length);
            buffer.put(key);
            buffer.putLong(position.getOffset());
            buffer.putLong(position.getLength());
        }
        return buffer.array();
    }

    public Map<ByteArrayKey, RecordPosition> decode(byte[] data) {
        if (data == null || data.length < Integer.BYTES) {
            throw new IllegalArgumentException("Invalid KeyPosition data");
        }
        ByteBuffer buffer = ByteBuffer.wrap(data);
        int entryCount = buffer.getInt();
        if (entryCount < 0) {
            throw new IllegalArgumentException("Invalid entry count");
        }
        Map<ByteArrayKey, RecordPosition> keyPosition = new HashMap<>();
        for (int i = 0; i < entryCount; i++) {
            if (buffer.remaining() < Integer.BYTES) {
                throw new IllegalArgumentException("Missing key length");
            }
            int keyLength = buffer.getInt();
            if (keyLength <= 0 || buffer.remaining() < (long) keyLength + Long.BYTES * 2) {
                throw new IllegalArgumentException("Invalid key length");
            }
            byte[] key = new byte[keyLength];
            buffer.get(key);
            long offset = buffer.getLong();
            long length = buffer.getLong();
            RecordPosition position = new RecordPosition(offset, length);
            if (keyPosition.put(new ByteArrayKey(key), position) != null) {
                throw new IllegalArgumentException("Duplicate key");
            }
        }
        if (buffer.hasRemaining()) {
            throw new IllegalArgumentException("Unexpected trailing data");
        }
        return Map.copyOf(keyPosition);
    }
}