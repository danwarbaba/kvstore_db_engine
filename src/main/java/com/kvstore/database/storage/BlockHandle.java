package com.kvstore.database.storage;

import java.util.Objects;

public final class BlockHandle {
    private final long offset;
    private final long size;

    public BlockHandle(long offset, long size) {
        if(offset<0 || size<=0){
            throw new IllegalArgumentException("Offset or Size cannot be negative");
        }
        this.offset = offset;
        this.size = size;
    }


    public long getOffset() {
        return offset;
    }
    public long getSize() {
        return size;
    }

    @Override
    public boolean equals(Object obj) {
        if(obj==null || !(obj instanceof BlockHandle)){
            return false;
        }
        if (((BlockHandle)obj).offset == this.offset && ((BlockHandle)obj).size == this.size ) {
            return true;
        }
        return false;
    }
    @Override
    public int hashCode() {
        return Objects.hash(offset, size);
    }
}
