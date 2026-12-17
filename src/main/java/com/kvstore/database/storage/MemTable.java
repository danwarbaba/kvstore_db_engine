package com.kvstore.database.storage;

import com.kvstore.database.exception.RecordTooLargeException;
import com.kvstore.database.utility.StoreDefaults;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;

public class MemTable {
    private final List<DataBlock> dataBlocks;
    private MemTableState state;
    private DataBlock currentBlock;
    private int noOfKeys;

    public MemTable() {
        this.dataBlocks = new ArrayList<>();
        state = MemTableState.MUTABLE;
        currentBlock = new DataBlock();
    }

    public void addRecord(byte[] encodedRecord, byte[] key){
        if(state == MemTableState.IMMUTABLE) throw new IllegalStateException("MemTable is immutable");
        if(encodedRecord ==null || key==null)throw new NullPointerException("Fields cannot be null");
        if(encodedRecord.length ==0 || key.length ==0)throw new IllegalArgumentException("Fields cannot be null");
        if(encodedRecord.length > StoreDefaults.MAX_DATABLOCK_SIZE) throw new RecordTooLargeException();

        if(hasSpace(encodedRecord.length)){
            currentBlock.addRecord(encodedRecord, key);
        }else{
            addBlock(encodedRecord, key);
        }

    }

    private void addBlock(byte[] encodedRecord, byte[] key){
        if(state == MemTableState.IMMUTABLE){
            throw new IllegalStateException("MemTable is immutable");
        }
        if(currentBlock.getState() !=DataBlockState.OPEN){//bug
            throw new IllegalStateException("MemTable is not yet sealed");
        }
        if(dataBlocks.size()+2>StoreDefaults.MAX_DATBLOCK_COUNT){
            throw new IllegalStateException("MemTable is full");
        }

        seal();
        dataBlocks.add(currentBlock);
        noOfKeys+=currentBlock.getNoOfKeys();
        currentBlock =addDataBlock(encodedRecord, key);

    }

    private DataBlock addDataBlock(byte[] encodedRecord, byte[] key){

        DataBlock sampleData= new DataBlock();
        sampleData.addRecord(encodedRecord, key);

        return sampleData;
    }

    private boolean hasSpace(long size){
        if(size <=0){
            throw new IllegalArgumentException("Size must be greater than zero");
        }
        if(size<=StoreDefaults.MAX_DATABLOCK_SIZE-currentBlock.getCurrentSize()){
            return true;
        }
        return false;
    }

    public MemTableState getState(){
        return state;
    }

    public long memTableSize(){
        long size=0;
        if(currentBlock!=null) size=currentBlock.getCurrentSize();

        for(DataBlock db:dataBlocks){
            size+=db.getCurrentSize();
        }

        return size;
    }

    public long dataBlockSize(){
        long size=0;
        if(currentBlock!=null) size=currentBlock.getCurrentSize();
        return size;
    }

    private void seal(){
        if(state == MemTableState.IMMUTABLE){
            throw new IllegalStateException("MemTable is immutable");
        }
        if(currentBlock.getState() !=DataBlockState.OPEN){
            throw new IllegalStateException("MemTable is not yet sealed");
        }

        currentBlock.seal();
    }

    public void makeImmutable(){
        if(state == MemTableState.IMMUTABLE){
            throw new IllegalStateException("MemTable is immutable");
        }
        if(currentBlock.getState() == DataBlockState.OPEN && !(currentBlock.getCurrentSize()<=0)){
            seal();
            dataBlocks.add(currentBlock);
            noOfKeys+=currentBlock.getNoOfKeys();
        }
        currentBlock=null;
        state = MemTableState.IMMUTABLE;
    }

    public DataBlockSearchResult checkDataBlock(byte[] key) { // update it
        if (key==null) {
            throw new NullPointerException("key cannot null");
        }
        if (key.length==0) {
            throw new IllegalArgumentException("key cannot empty");
        }

        DataBlockSearchResult result=null;
        RecordPosition position;

        if (currentBlock!=null) {
            position=currentBlock.getRecordPosition(key);
            if (position!=null) {
                result=new DataBlockSearchResult(currentBlock, position);
            }
        }

        if (result==null) {
            ListIterator<DataBlock> iterator =
                    dataBlocks.listIterator(dataBlocks.size());

            while (iterator.hasPrevious()) {
                DataBlock block=iterator.previous();
                position=block.getRecordPosition(key);

                if (position!=null) {
                    result=new DataBlockSearchResult(block, position);
                    break;
                }
            }
        }
        return result;
    }

    public boolean canAccommodate(int recordSize) {
        if (state==MemTableState.IMMUTABLE) throw new IllegalStateException("MemTable is immutable");

        if (recordSize<=0) throw new IllegalArgumentException("Size must be greater than zero");

        if (hasSpace(recordSize)) return true;

        return dataBlocks.size() + 2 <= StoreDefaults.MAX_DATBLOCK_COUNT;
    }

    public int getNoOfKeys(){
        return noOfKeys;
    }

    public List<DataBlock> getDataBlocks(){
        if(state!=MemTableState.IMMUTABLE) throw new IllegalStateException("MemTable is immutable");
        return dataBlocks;
    }

}
