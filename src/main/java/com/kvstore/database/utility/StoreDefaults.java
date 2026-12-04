package com.kvstore.database.utility;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public class StoreDefaults {
    public static final int CHAR_BYTE_SIZE=1;
    public static final int MAX_RECORD_SIZE = 4 * 1024 * 1024; // 4 MB
    public static final int MAX_WRITE_SIZE = 32 * 1024 * 1024;//32mb
    public static final int MAX_READ_SIZE = 32 * 1024 * 1024;//32mb
    public static final double FALSE_POSITIVE_PROBABILITY =0.01;
    public static final int MAX_DATABLOCK_SIZE=4 * 1024 * 1024;//4mb
    public static final int MAX_DATBLOCK_COUNT=8;

    public static String decodeKey(byte[] keyBytes) {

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
}
