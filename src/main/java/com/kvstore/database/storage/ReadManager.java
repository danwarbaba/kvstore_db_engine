package com.kvstore.database.storage;

import java.io.IOException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.List;

public class ReadManager {
    private final MemTableSearcher memTableSearcher;
    private final SSTableReader sstableReader;

    public ReadManager(MemTableSearcher memTableSearcher,
                       SSTableReader sstableReader
    ) {
        if(memTableSearcher == null ||
                sstableReader == null
        )
            throw new NullPointerException("Fields Cannot be null!");


        this.memTableSearcher = memTableSearcher;
        this.sstableReader = sstableReader;
    }

    public Record get(byte[] key) throws IOException, NoSuchAlgorithmException {
        Record record = null;

        if(sendReqForMemables()){
            record = memTableSearcher.get(key);
            if(record != null) {
                return record;
            }
        }

        if(sendReqForPaths()){
            record = sstableReader.get(key);
            if(record != null) {
                return record;
            }
        }

        return record;
    }

    private boolean sendReqForMemables(){
        //request for the memtables, and memtables will be directly injected to the MemTableSearcher

        return true;
    }
    private boolean sendReqForPaths(){
        //request for the path[], and path[] will be directly injected to the SSTableReader
        return true;
    }

}
