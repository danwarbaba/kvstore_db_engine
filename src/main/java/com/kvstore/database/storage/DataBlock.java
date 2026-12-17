package com.kvstore.database.storage;

import com.kvstore.database.exception.IllegalRecordInsertionException;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class DataBlock {
    private final ByteArrayOutputStream data;
    private byte[] firstKey;
    private byte[] lastKey;
    private int currentSize;
    private DataBlockState state;

    private final Map<ByteArrayKey, RecordPosition> keyPosition;

    public DataBlock() {
        state = DataBlockState.OPEN;
        data = new ByteArrayOutputStream();
        keyPosition = new HashMap<>();
    }

    public void addRecord(byte[] encodedRecord, byte[] key) {

        if(state == DataBlockState.SEALED){
            throw new IllegalRecordInsertionException("Already sealed");
        }

        if(encodedRecord==null || key==null){
            throw new NullPointerException("null values are not allowed!");
        }
        if(key.length==0 || encodedRecord.length==0)
        {
            throw new IllegalArgumentException("unsupported arguments!");
        }

        keyPosition.put(new ByteArrayKey(key), new RecordPosition(data.size(),  encodedRecord.length));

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

    public RecordPosition getRecordPosition(byte[] key) {
        if(key==null)throw new NullPointerException("key cannot be null!");
        if(key.length ==0) throw new IllegalArgumentException("key length cannot be zero!");

        return keyPosition.get(new ByteArrayKey(key));
    }

    public int getNoOfKeys(){
        return keyPosition.size();
    }

    public Map<ByteArrayKey, RecordPosition>  getKeyPosition() {
        return keyPosition;
    }
}
