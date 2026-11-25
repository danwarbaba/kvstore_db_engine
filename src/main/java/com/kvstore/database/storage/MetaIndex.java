package com.kvstore.database.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class MetaIndex {
    private final Map<String, byte[]> metaIndex;
    private MetaIndexState state;

    public MetaIndex() {
        metaIndex = new HashMap<>();
        state=MetaIndexState.BUILDING;
    }

    public void addEntry(String key, byte[] handle) {
        if(state==MetaIndexState.SEALED) {
            throw new IllegalStateException("Already sealed!");
        }
        if(key==null || handle==null) {
            throw new NullPointerException("key or handle is null");
        }
        if(key.isBlank()){
            throw new IllegalArgumentException("key is blank");
        }
        if(metaIndex.containsKey(key)) {
            throw new IllegalArgumentException("key already exists");
        }

        metaIndex.put(key, handle.clone());
    }

    public void seal(){
        if(state==MetaIndexState.SEALED) {
            throw new IllegalStateException("Already sealed!");
        }
        state = MetaIndexState.SEALED;
    }

    public Optional<byte[]> getEntry(String key){
        if(key==null){
            throw new NullPointerException("key is null");
        }
        if(key.isBlank()){throw new IllegalArgumentException("key is blank");}
        return Optional.ofNullable(metaIndex.get(key));
    }

    public Map<String, byte[]> getMetaIndex() {
        return Map.copyOf(metaIndex);
    }
    public MetaIndexState getState() {
        return state;
    }
}
