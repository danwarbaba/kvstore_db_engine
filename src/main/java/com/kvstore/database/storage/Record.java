
package com.kvstore.database.storage;

public class Record {

    public Record(String key, byte[] value,
                  long sequenceNumber, RecordType type) {
        this(key, value, sequenceNumber, type, true);
    }

    private Record(String key, byte[] value,
                   long sequenceNumber, RecordType type,
                   boolean copyValue) {

        // Validation
        if (key == null)
            throw new NullPointerException("Null key are not allowed");

        if (sequenceNumber < 0)
            throw new IllegalArgumentException("Sequence number is negative");

        if (type == null)
            throw new NullPointerException("Null type are not allowed");

        if (type == RecordType.PUT && value == null)
            throw new IllegalArgumentException("PUT record requires a value");

        if (type == RecordType.DELETE && value != null)
            throw new IllegalArgumentException("DELETE record cannot have a value");

        this.key = key;
        this.value = value == null ? null :
                (copyValue ? value.clone() : value);

        this.sequenceNumber = sequenceNumber;
        this.type = type;
    }

    // Internal factory method: takes ownership of the value array
    static Record fromOwnedValue(String key, byte[] value,
                                 long sequenceNumber, RecordType type) {

        return new Record(key, value, sequenceNumber, type, false);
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
