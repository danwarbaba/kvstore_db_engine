package com.kvstore.database.storage;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.BitSet;

public class BloomFilter {
    private BitSet bitSet;
    private int bitSize;
    private int hashCount;
    private int insertedKeyCount;

    public BloomFilter(int bitSize, int hashCount) {
        if (bitSize<=0) {throw new IllegalArgumentException("Bit size must be greater than zero.");}
        if (hashCount<=0) {throw new IllegalArgumentException("Hash count must be greater than zero.");}
        bitSet =new BitSet(bitSize);
        this.bitSize=bitSize;
        this.hashCount=hashCount;
    }

    private ByteBuffer getBuffer(byte[] key) throws NoSuchAlgorithmException {
        if(key==null) {
            throw new IllegalArgumentException("Key can't be null.");
        }
        if(key.length<=0) {
            throw new IllegalArgumentException("Key can't be blank.");
        }
        MessageDigest digest;
        digest=MessageDigest.getInstance("SHA-256");
        byte[] hashValue=digest.digest(key);
        ByteBuffer buffer= ByteBuffer.wrap(hashValue);
        buffer.order(ByteOrder.BIG_ENDIAN);

        return buffer;
    }
    private long getHashes(ByteBuffer buffer) {
        return Math.floorMod(buffer.getLong(),bitSize);
    }



    public void add(byte[] key) throws NoSuchAlgorithmException {
        ByteBuffer buffer= getBuffer(key);

        long h1 = getHashes(buffer);
        long h2 = getHashes(buffer);
        if(h2==0)h2=1;
        for (int i = 0; i < hashCount; i++) {
            int pos = (int) ((h1 + i * h2) % bitSize);
            bitSet.set(pos);
        }

        insertedKeyCount++;

    }

    public boolean mightContain(byte[] key)throws NoSuchAlgorithmException {
        ByteBuffer buffer = getBuffer(key);
        long h1 = getHashes(buffer);
        long h2 = getHashes(buffer);
        if(h2==0)h2=1;

        for (int i =0; i< hashCount;i++) {
            int pos=(int) ((h1 + i * h2) % bitSize);
            if(!bitSet.get(pos)){
                return false;
            }
        }
        return true;
    }

    public int getInsertedKeyCount() {
        return insertedKeyCount;
    }

    public byte[] serialize() {
        byte[] bitSetBytes=bitSet.toByteArray();

        ByteBuffer buffer =ByteBuffer.allocate(
                Integer.BYTES*4+bitSetBytes.length
        );
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(bitSize);
        buffer.putInt(hashCount);
        buffer.putInt(insertedKeyCount);
        buffer.putInt(bitSetBytes.length);
        buffer.put(bitSetBytes);

        return buffer.array();
    }

    public static BloomFilter deserialize(byte[] data) {
        if (data==null||data.length<Integer.BYTES * 4) {
            throw new IllegalArgumentException("Invalid BloomFilter data.");
        }

        ByteBuffer buffer=ByteBuffer.wrap(data);
        buffer.order(ByteOrder.BIG_ENDIAN);

        int bitSize=buffer.getInt();
        int hashCount=buffer.getInt();
        int insertedKeyCount=buffer.getInt();
        int bitSetLength=buffer.getInt();

        if (bitSize<=0 || hashCount<=0 || insertedKeyCount<0
                || bitSetLength<0 || bitSetLength!=buffer.remaining()) {
            throw new IllegalArgumentException("Corrupted BloomFilter data.");
        }

        byte[] bitSetBytes =new byte[bitSetLength];
        buffer.get(bitSetBytes);

        BitSet bitSet =BitSet.valueOf(bitSetBytes);

        if (bitSet.length()>bitSize) {
            throw new IllegalArgumentException("BitSet exceeds configured bit size.");
        }

        BloomFilter bloomFilter=new BloomFilter(bitSize, hashCount);
        bloomFilter.bitSet = bitSet;
        bloomFilter.insertedKeyCount = insertedKeyCount;

        return bloomFilter;
    }

}
