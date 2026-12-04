package com.kvstore.database.storage;

import java.util.Arrays;

public class ByteArrayKey {
    private final byte[] key;

    public ByteArrayKey(byte[] key) {
        if (key == null) {throw new NullPointerException("key cannot be null!");}
        if(key.length ==0) throw new IllegalArgumentException("key length cannot be empty!");
        this.key = key.clone();
    }

    @Override
    public boolean equals(Object obj) {
        if(!(obj instanceof ByteArrayKey byteArrayKey)){
            return false;
        }
        if(!Arrays.equals(this.key, byteArrayKey.key)){
            return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(key);
    }
    public byte[] getKey() {
        return key.clone();
    }
}
