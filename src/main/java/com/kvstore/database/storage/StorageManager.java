package com.kvstore.database.storage;

public class StorageManager {
    private MemTable activeTable;
    private MemTable[] immutableTables;
    private SSTableReader sstReader;
    private MemTableSearcher memTableSearcher;



}
