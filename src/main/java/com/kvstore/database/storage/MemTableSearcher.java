package com.kvstore.database.storage;

import java.util.Arrays;

public class MemTableSearcher {
    private final MemTable memTable;

    public MemTableSearcher(MemTable memTable) {
        if(memTable==null) throw new NullPointerException("memTable cannot be null");

        this.memTable = memTable;
    }

    public byte[] get(byte[] key){
        if(key==null)throw new NullPointerException("Field cannot be null!");
        if(key.length == 0)throw new IllegalArgumentException("Field cannot be empty!");

        DataBlockSearchResult result = memTable.checkDataBlock(key);
        if(result==null){
            return null;
        }
        return getFrombytes(result);
    }

    private byte[] getFrombytes(DataBlockSearchResult dataBlockSearchResult){
        if(dataBlockSearchResult==null)throw new NullPointerException("Field cannot be null!");

        DataBlock block=dataBlockSearchResult.getDataBlock();
        RecordPosition recordPosition=dataBlockSearchResult.getRecordPosition();
        return Arrays.copyOfRange(block.getData(),
                Math.toIntExact(recordPosition.getOffset()),
                Math.addExact(
                        Math.toIntExact(recordPosition.getOffset())
                                ,
                                Math.toIntExact(recordPosition.getLength())
                )
        );

    }
}
