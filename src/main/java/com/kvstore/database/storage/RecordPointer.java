package com.kvstore.database.storage;

import java.util.Objects;

public final class RecordPointer {
    private final String sstId;
    private final long length;
    private final long offset;

    public RecordPointer(String sstId, long length, long offset){
        //validations
        if (sstId == null) throw new NullPointerException("sstId is null");
        if(sstId.isBlank()) throw new IllegalArgumentException("sstId is empty");
        if(length <= 0) throw new IllegalArgumentException("length is negative");
        if(offset < 0) throw new IllegalArgumentException("offset is negative");

        this.sstId = sstId;
        this.length = length;
        this.offset = offset;
    }


    //Getters
    public String getSstId() {
        return sstId;
    }
    public long getLength() {
        return length;
    }
    public long getOffset() {
        return offset;
    }

    //additional info
    @Override
    public boolean equals(Object obj) {
        if(obj==null || !(obj instanceof RecordPointer)) return false;

        RecordPointer recordPointer = (RecordPointer)obj;
        return recordPointer.sstId.equals(this.sstId)
                && recordPointer.offset == this.offset
                && recordPointer.length == this.length;
    }
    @Override
    public int hashCode() {
        return Objects.hash(sstId, offset, length);
    }
    @Override
    public String toString() {
        return "SSTId: " + sstId + ", Length: " + length + ", Offset: " + offset;
    }
}
