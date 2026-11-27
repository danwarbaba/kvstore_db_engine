package com.kvstore.database.storage;

import com.kvstore.database.exception.IllegalRecordInsertionException;

import java.util.*;

public final class IndexBlock {
    private final NavigableMap<byte[], BlockHandle> blocks;
    private IndexBlockState state;

    public IndexBlock() {
        blocks = new TreeMap<>(Arrays::compareUnsigned);
        state = IndexBlockState.BUILDING;
    }

    public void add(byte[] key, BlockHandle handle) {
        if(state == IndexBlockState.SEALED) {
            throw new IllegalStateException("Ivalid State");
        }
        if(handle == null || key==null){throw new NullPointerException("Fields can't be null");}
        if(key.length == 0){throw new IllegalArgumentException("key cannot be empty");}
        if(blocks.containsKey(key)){
            throw new IllegalArgumentException("key already exists");
        }

        blocks.put(key.clone(), handle);
    }

    public Optional<BlockHandle> get(byte[] key) {
        if(key == null){throw new NullPointerException("Fields can't be null");}
        if(key.length == 0){throw new IllegalArgumentException("key cannot be empty");}

        return Optional.ofNullable(blocks.get(key));
    }

    public NavigableMap<byte[], BlockHandle> getEntries() {
        NavigableMap<byte[], BlockHandle> localBlocks = new TreeMap<>(Arrays::compareUnsigned);
        for(Map.Entry<byte[], BlockHandle> entry : blocks.entrySet()){
            localBlocks.put(entry.getKey().clone(), entry.getValue());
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
