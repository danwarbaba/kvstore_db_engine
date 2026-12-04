
package com.kvstore.database.storage;

import com.kvstore.database.exception.IllegalRecordInsertionException;

import java.util.*;

public final class IndexBlock {
    private final NavigableMap<byte[], Map.Entry<Integer, BlockHandle>> blocks;
    private IndexBlockState state;

    public IndexBlock() {
        blocks = new TreeMap<>(Arrays::compareUnsigned);
        state = IndexBlockState.BUILDING;
    }

    public void add(byte[] key, int dataBlockId, BlockHandle handle) {
        if(state == IndexBlockState.SEALED) {
            throw new IllegalStateException("Ivalid State");
        }
        if(handle == null || key==null){throw new NullPointerException("Fields can't be null");}
        if(key.length == 0){throw new IllegalArgumentException("key cannot be empty");}
        if(dataBlockId < 0){throw new IllegalArgumentException("Invalid DataBlock ID");}
        if(blocks.containsKey(key)){
            throw new IllegalArgumentException("key already exists");
        }

        blocks.put(key.clone(), Map.entry(dataBlockId, handle));
    }

    public Optional
            <Map.Entry<byte[], Map.Entry<Integer, BlockHandle>>> get(byte[] key) {
        if(key == null){throw new NullPointerException("Fields can't be null");}
        if(key.length == 0){throw new IllegalArgumentException("key cannot be empty");}

        return Optional.ofNullable(blocks.floorEntry(key));
    }

    public NavigableMap<byte[], Map.Entry<Integer, BlockHandle>> getEntries() {
        NavigableMap<byte[], Map.Entry<Integer, BlockHandle>> localBlocks = new TreeMap<>(Arrays::compareUnsigned);
        for(Map.Entry<byte[], Map.Entry<Integer, BlockHandle>> entry : blocks.entrySet()){
            localBlocks.put(entry.getKey().clone(), Map.entry(entry.getValue().getKey(), entry.getValue().getValue()));
        }
        return Collections.unmodifiableNavigableMap(localBlocks);
    }

    public void seal(){
        state = IndexBlockState.SEALED;
    }

    public IndexBlockState getState() {
        return state;
    }
}
