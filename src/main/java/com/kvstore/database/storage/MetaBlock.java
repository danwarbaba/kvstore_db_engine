
package com.kvstore.database.storage;

public final class MetaBlock {

    private final byte[] data;
    private final ScalableBloomFilter scalableBloomFilter;


    public MetaBlock(ScalableBloomFilter scalableBloomFilter) {
        if (scalableBloomFilter == null) {
            throw new IllegalArgumentException(
                    "ScalableBloomFilter cannot be null."
            );
        }

        this.scalableBloomFilter = scalableBloomFilter;
        this.data=scalableBloomFilter.serialize();
    }

    private MetaBlock(byte[] data, ScalableBloomFilter scalableBloomFilter) {
        this.data=data.clone();
        this.scalableBloomFilter=scalableBloomFilter;
    }

    public byte[] getData() {
        return data.clone();
    }

    public int getSize() {
        return data.length;
    }

    public ScalableBloomFilter getScalableBloomFilter() {
        return scalableBloomFilter;
    }

    public static MetaBlock deserialize(byte[] data) {
        if (data==null|| data.length==0) {
            throw new IllegalArgumentException(
                    "MetaBlock data cannot be empty."
            );
        }

        ScalableBloomFilter scalableBloomFilter =
                ScalableBloomFilter.deserialize(data);

        return new MetaBlock(data, scalableBloomFilter);
    }
}
