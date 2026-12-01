package com.kvstore.database.storage;

import java.nio.charset.StandardCharsets;

public class ReadManager {
    private final MemTableSearcher memTableSearcher;
    private final SSTableReader sstableReader;
    private final RecordCodec recordCodec;
    public ReadManager(MemTableSearcher memTableSearcher,
                       SSTableReader sstableReader,
                       RecordCodec recordCodec) {
        if(memTableSearcher == null ||
                sstableReader == null ||
                recordCodec == null)
            throw new NullPointerException("Fields Cannot be null!");


        this.memTableSearcher = memTableSearcher;
        this.sstableReader = sstableReader;
        this.recordCodec =recordCodec;
    }

    public Record get(String key) {
        if(key==null)throw new NullPointerException("Field cannot be null!");
        if(key.isBlank())throw new IllegalArgumentException("Field cannot be blank!");

        memTableSearcher.get(key.getBytes(StandardCharsets.UTF_8));

        return null;
    }


}
