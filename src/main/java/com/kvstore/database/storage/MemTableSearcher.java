package com.kvstore.database.storage;

import java.io.IOException;
import java.util.Arrays;

public class MemTableSearcher {
    private final MemTable memTable;

    public MemTableSearcher(MemTable memTable) {
        if(memTable==null) throw new NullPointerException("memTable cannot be null");

        this.memTable = memTable;
    }

    public Record get(byte[] key) throws IOException {
        if(key==null)throw new NullPointerException("Field cannot be null!");
        if(key.length == 0)throw new IllegalArgumentException("Field cannot be empty!");

        DataBlockSearchResult result = memTable.checkDataBlock(key);
        if(result==null){
            return null;
        }
        return getBytes(result);
    }

    private Record getBytes(DataBlockSearchResult dataBlockSearchResult) throws IOException {
        if(dataBlockSearchResult==null)throw new NullPointerException("Field cannot be null!");

        DataBlock block=dataBlockSearchResult.getDataBlock();
        RecordPosition recordPosition=dataBlockSearchResult.getRecordPosition();
        byte[] data = Arrays.copyOfRange(block.getData(),
                Math.toIntExact(recordPosition.getOffset()),
                Math.addExact(
                        Math.toIntExact(recordPosition.getOffset())
                                ,
                                Math.toIntExact(recordPosition.getLength())
                )
        );
        return getRecord(data);
    }

    public Record getRecord(byte[] data) throws IOException {
        if(data==null)throw new NullPointerException("Field cannot be null!");
        if(data.length == 0)throw new IllegalArgumentException("Field cannot be empty!");

        RecordCodec codec = new RecordCodec();
        return codec.decoding(data);
    }
}
