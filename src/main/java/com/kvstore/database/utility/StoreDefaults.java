package com.kvstore.database.utility;

public class StoreDefaults {
    public static final int CHAR_BYTE_SIZE=1;
    public static final int MAX_RECORD_SIZE = 4 * 1024 * 1024; // 4 MB
    public static final int MAX_WRITE_SIZE = 32 * 1024 * 1024;//32mb
    public static final int MAX_READ_SIZE = 32 * 1024 * 1024;//32mb
    public static final double FALSE_POSITIVE_PROBABILITY =0.01;
    public static final int MAX_DATABLOCK_SIZE=4 * 1024 * 1024;//4mb
    public static final int MAX_DATBLOCK_COUNT=8;
}
