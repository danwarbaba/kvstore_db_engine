package com.kvstore.database.utility;

public class StoreDefaults {
    public static final int CHAR_BYTE_SIZE=1;
    public static final int MAX_RECORD_SIZE = 16 * 1024 * 1024; // 16 MB
    public static final int MAX_WRITE_SIZE = 32 * 1024 * 1024;//32mb
    public static final int MAX_READ_SIZE = 32 * 1024 * 1024;//32mb
    public static final double FALSE_POSITIVE_PROBABILITY =0.01;

    public static byte[] getStringBytes(String str){
        return str.getBytes();
    }
}
