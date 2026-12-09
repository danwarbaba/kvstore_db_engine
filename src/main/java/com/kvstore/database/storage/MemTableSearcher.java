package com.kvstore.database.storage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MemTableSearcher {
    private MemTable activeMemTable;
    private final List<MemTable> tables;
    private final RecordCodec codec;

    public MemTableSearcher(MemTable activeMemTable, List<MemTable> tables) {
        if(activeMemTable==null) throw new NullPointerException("memTable cannot be null");

        this.tables = tables;
        this.activeMemTable = activeMemTable;
        codec =new RecordCodec();
    }

    public Record get(byte[] key) throws IOException {
        Record record = null;
        record = getInfo(key, activeMemTable);
        if(record!=null) return record;

        for(MemTable memTable : tables) {
            Record r =getInfo(key, memTable);
            if(record==null) record = r;
            else{
                if(r!=null && r.getSequenceNumber()>record.getSequenceNumber()){
                    record=r;
                }
            }
        }
        return record;
    }



    private Record getInfo(byte[] key, MemTable memTable) throws IOException {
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

    private Record getRecord(byte[] data) throws IOException {
        if(data==null)throw new NullPointerException("Field cannot be null!");
        if(data.length == 0)throw new IllegalArgumentException("Field cannot be empty!");

        return codec.decoding(data);
    }

    public void setActiveTable(MemTable activeMemTable){
        if(activeMemTable==null) throw new NullPointerException("memTable cannot be null");
        this.activeMemTable = activeMemTable;
    }
}
