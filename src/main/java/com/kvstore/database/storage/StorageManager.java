package com.kvstore.database.storage;

import com.kvstore.database.exception.RecordTooLargeException;
import com.kvstore.database.utility.StoreDefaults;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StorageManager {
    private ActiveBuffer buffer;
    private ExecutorService service;
    private final List<MemTable> immutableTables;
    private final MemTableSearcher memTableSearcher;
    public final RecordCodec codec;
    private SSTableReader sstReader;
    //maintain the path of the manifest file, we have not develop first soo ignore it will see latter

    public StorageManager() {
        service = Executors.newSingleThreadExecutor();
        this.immutableTables = new ArrayList<>();
        memTableSearcher=new MemTableSearcher(immutableTables);
        buffer = new ActiveBuffer();
        this.codec = new RecordCodec();
        //i kep empty just for now I need to develop after the storage engine
    }

    /*
    need to make changes on the method write
    1. remove the active Memtable not required
    2. directly create a table, and add it to the list,
     because we already have the entire data inside the buffer
     soo we are not maintain the active Memtable
    *\
     */
    public void write(Record record) throws IOException {
        if(record == null)throw new NullPointerException("record is null");

        byte[] key=record.getKey().getBytes(StandardCharsets.UTF_8);
        byte[] data = codec.encoding(record);


        if(buffer.canAccommodate(data.length+key.length)){
           buffer.addRecord(key, data);
           return;
        }

        buffer.freeze();
        ActiveBuffer immutableBuffer = buffer;
        //creating a new Buffer, and adding the data
        buffer=new ActiveBuffer();
        buffer.addRecord(key, data);

        //This is for the transferring the data from ActiveBuffer -> MemTable
        try{
            service.submit(() -> {
                List<ActiveBuffer.BufferedRecord> records=immutableBuffer.getSortedRecords();
                MemTable table=new MemTable();
                for(ActiveBuffer.BufferedRecord bufRecord: records){
                    try {
                        writeToMemTable(bufRecord.getKey(), bufRecord.getEncodedRecord(), table);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }
                table.makeImmutable();
                immutableTables.add(table);
            });

        }catch (Exception e){
            e.printStackTrace();
        }
    }


    private void writeToMemTable(byte[] key, byte[] data, MemTable table) throws IOException {
        if(key==null || data==null) throw new NullPointerException("key or data cannot be null");
        if(data.length==0 || key.length==0) throw new IllegalArgumentException("key or data cannot be empty");

        if (data.length > StoreDefaults.MAX_WRITE_SIZE) throw new RecordTooLargeException();
        MemTable memTable = new MemTable();
        table.addRecord(key, data);
    }
    public void flushMemtable(){

    }






    public Record search(byte[] key) throws IOException {
        if(key==null) throw new NullPointerException("key is null");
        return memTableSearcher.get(key);
    }
}