package com.kvstore.database.storage;

import com.kvstore.database.utility.StoreDefaults;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

public class ScalableBloomFilter {
    private List<BloomFilter> bloomFilters;
    private BloomFilter currentFilter;
    private final int hashCount;
    private int expectedCapacity;
    private int bitSize;

    public ScalableBloomFilter(int expectedCapacity, int hashCount) {
        if (hashCount <= 0 || expectedCapacity <= 0) {throw new IllegalArgumentException("Invalid Arguments");}
        this.expectedCapacity = expectedCapacity;
        this.hashCount=hashCount;
        this.bitSize=calculateBitSize();

        bloomFilters = new ArrayList<>();
        currentFilter = new BloomFilter(bitSize, hashCount);
        bloomFilters.add(currentFilter);
    }
    public boolean mightContain(byte[] key) throws NoSuchAlgorithmException {
        for (int i=bloomFilters.size()-1;i>=0;i--) {
            if (bloomFilters.get(i).mightContain(key)) {
                return true;
            }
        }
        return false;
    }

    public void add(byte[] key) throws NoSuchAlgorithmException {
        if(currentFilter.getInsertedKeyCount() >= expectedCapacity){
            createFilter();
        }
        currentFilter.add(key);

    }

    private int calculateBitSize(){
        return (int)Math.ceil((-hashCount*expectedCapacity)
                / (Math.log(1-Math.pow(StoreDefaults.FALSE_POSITIVE_PROBABILITY,
                1.0/hashCount))));
    }

    private void createFilter(){
        currentFilter = new BloomFilter(bitSize, hashCount);
        bloomFilters.add(currentFilter);
    }

    public byte[] serialize() {
        List<byte[]> serializedFilters = new ArrayList<>();
        int totalSize=Integer.BYTES * 4;

        for (BloomFilter filter :bloomFilters) {
            byte[] data=filter.serialize();
            serializedFilters.add(data);
            totalSize += Integer.BYTES + data.length;
        }

        ByteBuffer buffer=ByteBuffer.allocate(totalSize);
        buffer.order(java.nio.ByteOrder.BIG_ENDIAN);

        buffer.putInt(expectedCapacity);
        buffer.putInt(hashCount);
        buffer.putInt(bitSize);
        buffer.putInt(bloomFilters.size());

        for (byte[] data:serializedFilters) {
            buffer.putInt(data.length);
            buffer.put(data);
        }

        return buffer.array();
    }

    public static ScalableBloomFilter deserialize(byte[] data) {
        if (data == null|| data.length<Integer.BYTES*4) {
            throw new IllegalArgumentException("Invalid ScalableBloomFilter data.");
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.order(java.nio.ByteOrder.BIG_ENDIAN);

        int expectedCapacity=buffer.getInt();
        int hashCount=buffer.getInt();
        int bitSize = buffer.getInt();
        int filterCount= buffer.getInt();

        if (expectedCapacity<= 0 || hashCount <= 0
                || bitSize<=0 ||filterCount <=0) {
            throw new IllegalArgumentException("Invalid ScalableBloomFilter metadata.");
        }

        ScalableBloomFilter scalableFilter =
                new ScalableBloomFilter(expectedCapacity, hashCount);

        if (scalableFilter.bitSize!= bitSize) {
            throw new IllegalArgumentException("Bloom filter bit size mismatch.");
        }

        List<BloomFilter> restoredFilters= new ArrayList<>();

        for (int i=0; i<filterCount; i++) {
            if (buffer.remaining() < Integer.BYTES) {
                throw new IllegalArgumentException("Incomplete BloomFilter length.");
            }

            int filterLength =buffer.getInt();

            if (filterLength<= 0 ||filterLength >buffer.remaining()) {
                throw new IllegalArgumentException("Invalid BloomFilter length.");
            }

            byte[] filterData =new byte[filterLength];
            buffer.get(filterData);

            BloomFilter filter =BloomFilter.deserialize(filterData);

            if (filterData.length < Integer.BYTES * 4) {
                throw new IllegalArgumentException("Invalid BloomFilter.");
            }

            restoredFilters.add(filter);
        }

        if (buffer.hasRemaining()) {
            throw new IllegalArgumentException("Unexpected trailing data.");
        }

        scalableFilter.bloomFilters =restoredFilters;
        scalableFilter.currentFilter =
                restoredFilters.get(restoredFilters.size() - 1);

        return scalableFilter;
    }

}
