package com.kvstore.database.storage;

public class DataBlockSearchResult {
    private final DataBlock dataBlock;
    private final RecordPosition recordPosition;

    public DataBlockSearchResult(DataBlock dataBlock, RecordPosition recordPosition) {
        if (dataBlock == null || recordPosition == null)throw new NullPointerException("Fields cannot be null");

        this.dataBlock = dataBlock;
        this.recordPosition = recordPosition;
    }

    public DataBlock getDataBlock() {
        return dataBlock;
    }
    public RecordPosition getRecordPosition() {
        return recordPosition;
    }
}
