package com.kvstore.database.storage;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public final class MetaIndexCodec {

    public byte[] encodeEntry(
            String key,
            BlockHandle handle) {

        if (key == null || handle == null) {
            throw new NullPointerException("Entry fields cannot be null");
        }

        if (key.isBlank()) {
            throw new IllegalArgumentException("Key is blank");
        }

        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);

        int totalSize = Math.addExact((Long.BYTES*2), keyBytes.length);

        ByteBuffer buffer = ByteBuffer.allocate(totalSize);

        buffer.putLong(handle.getOffset());
        buffer.putLong(handle.getSize());
        buffer.put(keyBytes);

        return buffer.array();
    }





    public DecodedEntry decodeEntry(byte[] encoded) {

        if (encoded == null) {
            throw new NullPointerException("Encoded data is null");
        }
        int totalLength = encoded.length;

        //Key Cannot be Empty, checking whether the key is empty or not if empty don't accept
        if (totalLength< 17) {
            throw new IllegalArgumentException("Invalid entry size");
        }

        ByteBuffer buffer = ByteBuffer.wrap(encoded);

        long offset = buffer.getLong();
        long size = buffer.getLong();

        int keyLength= totalLength-Long.BYTES*2;

        byte[] keyBytes = new byte[keyLength];
        buffer.get(keyBytes);

        String key = decodeKey(keyBytes);

        if (key.isBlank()) {
            throw new IllegalArgumentException("Invalid key");
        }

        BlockHandle handle = new BlockHandle(offset, size);

        return new DecodedEntry(key, handle);
    }


    private String decodeKey(byte[] keyBytes) {

        if (keyBytes == null) {
            throw new IllegalArgumentException("Key is null");
        }
        if(keyBytes.length == 0) {
            throw new IllegalArgumentException("Key is empty");
        }

        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder();

        decoder.onMalformedInput(CodingErrorAction.REPORT);
        decoder.onUnmappableCharacter(CodingErrorAction.REPORT);

        try {
            return decoder.decode(ByteBuffer.wrap(keyBytes)).toString();
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("Invalid UTF-8 key", e);
        }
    }

    public record DecodedEntry(
            String key,
            BlockHandle handle) {

    }
}

