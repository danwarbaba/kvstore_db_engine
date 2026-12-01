package com.kvstore.database.storage;

public class RecordPosition {
    private final long offset;
    private final long length;
    public RecordPosition(long offset, long length) {
        if (offset <0 || length <= 0) {throw new IllegalArgumentException("Fields cannot be empty!");}

        this.offset = offset;
        this.length = length;
    }
    public long getOffset() {
        return offset;
    }
    public long getLength() {
        return length;
    }
}
