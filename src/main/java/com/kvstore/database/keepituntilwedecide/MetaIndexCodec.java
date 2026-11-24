package com.kvstore.database.keepituntilwedecide;

import com.kvstore.database.storage.BlockHandle;
import com.kvstore.database.utility.StoreDefaults;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public final class MetaIndexCodec {

    public byte[] encodeEntry(
            String key,
            BlockHandle handle,
            MetaIndexState state) {

        if (key == null || handle == null || state == null) {
            throw new NullPointerException("Entry fields cannot be null");
        }

        if (key.isBlank()) {
            throw new IllegalArgumentException("Key is blank");
        }

        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);

        int totalSize = Math.addExact((Long.BYTES*2) + StoreDefaults.CHAR_BYTE_SIZE, keyBytes.length);

        ByteBuffer buffer = ByteBuffer.allocate(totalSize);

        buffer.putLong(handle.getOffset());
        buffer.putLong(handle.getSize());
        buffer.put((byte) state.getMode());
        buffer.put(keyBytes);

        return buffer.array();
    }

    public DecodedEntry decodeEntry(byte[] encoded) {

        if (encoded == null) {
            throw new NullPointerException("Encoded data is null");
        }

        if (encoded.length < 17) {
            throw new IllegalArgumentException("Invalid entry size");
        }

        ByteBuffer buffer = ByteBuffer.wrap(encoded);

        long offset = buffer.getLong();
        long size = buffer.getLong();

        char mode = (char) (buffer.get() & 0xFF);

        MetaIndexState state = switch (mode) {
            case 'B' -> MetaIndexState.BUILDING;
            case 'S' -> MetaIndexState.SEALED;
            default -> throw new IllegalArgumentException(
                    "Invalid MetaIndex state");
        };

        byte[] keyBytes = new byte[buffer.remaining()];
        buffer.get(keyBytes);

        String key = new String(keyBytes, StandardCharsets.UTF_8);

        if (key.isBlank()) {
            throw new IllegalArgumentException("Invalid key");
        }

        BlockHandle handle = new BlockHandle(offset, size);

        return new DecodedEntry(key, handle, state);
    }

    public record DecodedEntry(
            String key,
            BlockHandle handle,
            MetaIndexState state) {

    }
}

