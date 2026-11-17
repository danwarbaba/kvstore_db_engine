package com.kvstore.database.storage;
public class Record {
    public Record(String key, byte[] value,
                  long sequenceNumber, RecordType type)
            throws NullPointerException, IllegalArgumentException {
        //Validation
        if(key == null) throw new NullPointerException("Null key are not allowed");
        if(sequenceNumber<0) throw new IllegalArgumentException("Sequence number is negative");
        if(type == null) throw new NullPointerException("Null type are not allowed");
        if (type == RecordType.PUT && value == null) throw new IllegalArgumentException("PUT record requires a value");
        if (type == RecordType.DELETE && value != null) throw new IllegalArgumentException("DELETE record cannot have a value");


        this.key = key;
        this.value = value==null?null:value.clone();
        this.sequenceNumber = sequenceNumber;
        this.type = type;
    }

    private final String key;
    private final byte[] value;
    private final long sequenceNumber;
    private final RecordType type;

    public String getKey() {
        return key;
    }
    public byte[] getValue() {
        return value == null ? null : value.clone();
    }
    public long getSequenceNumber() {
        return sequenceNumber;
    }
    public RecordType getType() {
        return type;

    }


}
