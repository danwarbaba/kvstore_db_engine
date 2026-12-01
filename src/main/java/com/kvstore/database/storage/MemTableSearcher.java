package com.kvstore.database.storage;

public class MemTableSearcher {

    public byte[] get(byte[] key){
        if(key==null)throw new NullPointerException("Field cannot be null!");
        if(key.length == 0)throw new IllegalArgumentException("Field cannot be empty!");


        return null;
    }
}
