
package com.kvstore.database.storage;

import com.kvstore.database.utility.StoreDefaults;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;

public final class ActiveBuffer{

    private final ConcurrentSkipListMap<byte[], List<byte[]>> records;
    private long currentSize;
    private boolean frozen;
    private RecordCodec codec;

    public ActiveBuffer() {
        this.records = new ConcurrentSkipListMap<>(
                Arrays::compareUnsigned
        );
        this.currentSize = 0;
        this.frozen = false;
        codec = new RecordCodec();
    }

    public synchronized boolean canAccommodate(int recordSize) {
        if (recordSize <= 0) {
            throw new IllegalArgumentException(
                    "Record size must be greater than zero"
            );
        }

        return recordSize<= StoreDefaults.MAX_WRITE_SIZE - currentSize;
    }

    public synchronized void addRecord(
            byte[] encodedRecord, byte[] key) {

        if (frozen) {
            throw new IllegalStateException(
                    "ActiveBuffer is frozen"
            );
        }

        if (encodedRecord == null|| key == null) {
            throw new NullPointerException(
                    "Fields cannot be null"
            );
        }

        if (encodedRecord.length== 0 || key.length== 0) {
            throw new IllegalArgumentException(
                    "Fields cannot be empty"
            );
        }

        if (encodedRecord.length> StoreDefaults.MAX_RECORD_SIZE) {
            throw new IllegalArgumentException(
                    "Record exceeds maximum size"
            );
        }

        if (!canAccommodate(encodedRecord.length)) {
            throw new IllegalStateException(
                    "ActiveBuffer is full"
            );
        }

        byte[] storedKey = key.clone();
        byte[] storedRecord = encodedRecord.clone();

        records.compute(storedKey, (k, versions) -> {
            if (versions == null) {
                versions = new ArrayList<>();
            }

            versions.add(storedRecord);
            return versions;
        });

        currentSize += encodedRecord.length;
    }

    public synchronized List<BufferedRecord> getSortedRecords() {
        //this will give us the sorted,
        // records when we need to push the info to the datablocks

        List<BufferedRecord> result = new ArrayList<>();

        for (var entry : records.entrySet()) {
            for (byte[] encodedRecord : entry.getValue()) {
                result.add(
                        new BufferedRecord(
                                entry.getKey(),
                                encodedRecord
                        )
                );
            }
        }

        return List.copyOf(result);
    }

    public synchronized void freeze() {
        if (frozen) {
            throw new IllegalStateException(
                    "ActiveBuffer is already frozen"
            );
        }

        frozen = true;
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }

    public synchronized boolean isEmpty() {
        return records.isEmpty();
    }

    public synchronized long getCurrentSize() {
        return currentSize;
    }

    public synchronized Record get(byte[] key) throws IOException {
        Record record=null;
        List<byte[]> searchRecords = records.get(key);
        if(searchRecords==null) return  record;
        for(byte[] r : searchRecords) {
            Record rec = codec.decoding(r);
            if (record == null || rec.getSequenceNumber() > record.getSequenceNumber()) {
                record = rec;
            }

        }

        return record;
    }


    public static final class BufferedRecord {
        //it is like demo class which used to store the key, record
        //it is inner class so, it can be the public don't confuse

        private final byte[] key;
        private final byte[] encodedRecord;

        private BufferedRecord(byte[] key, byte[] encodedRecord) {
            this.key = key.clone();
            this.encodedRecord = encodedRecord.clone();
        }

        public byte[] getKey() {
            return key.clone();
        }


        public byte[] getEncodedRecord() {
            return encodedRecord.clone();
        }
    }
}
