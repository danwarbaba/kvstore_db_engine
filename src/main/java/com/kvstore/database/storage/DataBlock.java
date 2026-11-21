package com.kvstore.database.storage;

import com.kvstore.database.exception.IllegalRecordInsertionException;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

public class DataBlock {
    private final int DATABLOCK_SIZE=123;

    private ByteArrayOutputStream data;
    private byte[] firstKey;
    private byte[] lastKey;
    private int currentSize;
    private DataBlockState state;

    public DataBlock() {
        state = DataBlockState.OPEN;
        data = new ByteArrayOutputStream();
    }

    public void addRecord(byte[] encodedRecord, byte[] key) {

        if(state == DataBlockState.SEALED){
            throw new IllegalRecordInsertionException("Already sealed");
        }

        if(encodedRecord==null || key==null){
            throw new NullPointerException("null values are not allowed!");
        }
        if(key.length==0)
        {
            throw new IllegalArgumentException("unsupported arguments!");
        }
        data.writeBytes(encodedRecord);

        if(firstKey==null){
            firstKey = key.clone();
        }
        lastKey = key.clone();

        currentSize = currentSize + encodedRecord.length;
    }

    public void seal(){
        if(state == DataBlockState.SEALED){
            throw new IllegalStateException("Already sealed!");
        }
        state = DataBlockState.SEALED;
    }


    public byte[] getData() {
        return data.toByteArray();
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
