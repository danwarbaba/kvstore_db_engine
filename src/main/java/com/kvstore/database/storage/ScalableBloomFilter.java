package com.kvstore.database.storage;

import com.kvstore.database.utility.StoreDefaults;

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

    private static byte[] key(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
