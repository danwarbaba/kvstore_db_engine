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
                / (Math.log(1-Math.pow(StoreDefaults.FALSEPOSITIVEPROBABILITY,
                1.0/hashCount))));
    }

    private void createFilter(){
        currentFilter = new BloomFilter(bitSize, hashCount);
        bloomFilters.add(currentFilter);
    }


    private static byte[] key(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws NoSuchAlgorithmException {

        // Test 1: Insert and search in a single filter
        ScalableBloomFilter filter1 = new ScalableBloomFilter(3, 7);

        filter1.add(key("apple"));
        filter1.add(key("banana"));

        System.out.println("Test 1 - Apple: " +
                filter1.mightContain(key("apple")));

        // Test 2: Search for an absent key
        System.out.println("Test 2 - Absent key: " +
                filter1.mightContain(key("mango")));

        // Test 3: Force creation of multiple filters
        ScalableBloomFilter filter2 = new ScalableBloomFilter(2, 7);

        filter2.add(key("apple"));
        filter2.add(key("banana"));
        filter2.add(key("orange"));
        filter2.add(key("grape"));
        filter2.add(key("mango"));

        System.out.println("Test 3 - Apple in older filter: " +
                filter2.mightContain(key("apple")));

        System.out.println("Test 4 - Mango in latest filter: " +
                filter2.mightContain(key("mango")));

        // Test 5: Multiple inserted keys across filters
        String[] keys = {"apple", "banana", "orange", "grape", "mango"};

        boolean allFound = true;

        for (String value : keys) {
            if (!filter2.mightContain(key(value))) {
                allFound = false;
                break;
            }
        }

        System.out.println("Test 5 - All inserted keys found: " + allFound);

        // Test 6: Duplicate insertion
        filter2.add(key("apple"));

        System.out.println("Test 6 - Duplicate key: " +
                filter2.mightContain(key("apple")));

        // Test 7: Null key validation
        try {
            filter2.add(null);
            System.out.println("Test 7 - FAILED");
        } catch (IllegalArgumentException e) {
            System.out.println("Test 7 - PASSED: " + e.getMessage());
        }

        // Test 8: Empty key validation
        try {
            filter2.add(new byte[0]);
            System.out.println("Test 8 - FAILED");
        } catch (IllegalArgumentException e) {
            System.out.println("Test 8 - PASSED: " + e.getMessage());
        }

        // Test 9: Invalid constructor arguments
        try {
            new ScalableBloomFilter(0, 7);
            System.out.println("Test 9 - FAILED");
        } catch (IllegalArgumentException e) {
            System.out.println("Test 9 - PASSED: " + e.getMessage());
        }

        try {
            new ScalableBloomFilter(10, 0);
            System.out.println("Test 10 - FAILED");
        } catch (IllegalArgumentException e) {
            System.out.println("Test 10 - PASSED: " + e.getMessage());
        }
    }



}
