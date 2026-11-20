package com.kvstore.database.storage;

import java.io.Closeable;
import java.io.IOException;

public class DataBlock {
    private final int DATABLOCK_SIZE=123;

    private byte[] data;
    private byte[] firstKey;
    private byte[] lastKey;
    private int currentSize;
    private DataBlockState state;

    public DataBlock() {
        state = DataBlockState.OPEN;
        data = new byte[DATABLOCK_SIZE];
    }


    public byte[] getData() {
        return data.clone();
    }
    public byte[] getFirstKey() {
        return firstKey.clone();
    }
    public byte[] getLastKey() {
        return lastKey.clone();
    }
    public int getCurrentSize() {
        return currentSize;
    }
    public DataBlockState getState() {
        return state;
    }
}
