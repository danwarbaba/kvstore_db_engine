package com.kvstore.database.storage;

import com.kvstore.database.utility.StoreDefaults;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class RecordCodec {
    public byte[] encoding(Record record) throws NullPointerException, IllegalArgumentException {
        if (record == null)
            throw new NullPointerException("Null record are not accepted");

        byte[] keyBytes  = record.getKey().getBytes(StandardCharsets.UTF_8);
        byte[] valueBytes =record.getValue();
        int keyLength = keyBytes.length;
        char recordType = record.getType().getCode();
        long recordLength = Long.BYTES
                + StoreDefaults.CHAR_BYTE_SIZE
                +Integer.BYTES+
                keyLength ;

        if(valueBytes!=null){
            recordLength+= valueBytes.length;
        }
        if(recordLength +Integer.BYTES > StoreDefaults.MAX_RECORD_SIZE)
            throw new IllegalArgumentException("Record Limit Exceeded");

        ByteBuffer buffer = ByteBuffer.allocate((int)recordLength+Integer.BYTES);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putInt((int)recordLength);
        buffer.put((byte)recordType);
        buffer.putLong(record.getSequenceNumber());
        buffer.putInt(keyLength);
        buffer.put(keyBytes);
        if(valueBytes!=null) {
            buffer.put(valueBytes);
        }

        return buffer.array();
    }

    public Record decoding(byte[] data)throws NullPointerException, IllegalArgumentException {
        if (data == null)
            throw new NullPointerException("Null record are not accepted");

        if(data.length < Integer.BYTES){
            throw new IllegalArgumentException("Incomplete record: missing length prefix");
        }


        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.order(ByteOrder.BIG_ENDIAN);


        int recordLength = buffer.getInt();
        if(data.length > StoreDefaults.MAX_RECORD_SIZE){
            throw new IllegalArgumentException("Record Limit Exceeded");
        }
        if (recordLength != data.length - Integer.BYTES || recordLength < 13) {
            throw new IllegalArgumentException("Invalid record length");
        }

        char recordType = (char)buffer.get();
        long sequenceNumber = buffer.getLong();
        if(sequenceNumber < 0 ){
            throw new IllegalArgumentException("Invalid record sequence");
        }

        int keyLength = buffer.getInt();
        if (keyLength < 0 || keyLength > recordLength - 13) {
            throw new IllegalArgumentException("Invalid key length");
        }

        byte[] keyBytes = new byte[keyLength];
        buffer.get(keyBytes);


        RecordType type = null;
        if(recordType == RecordType.DELETE.getCode()){
            type = RecordType.DELETE;
        }else if(recordType == RecordType.PUT.getCode()){
            type = RecordType.PUT;
        }else{
            throw new IllegalArgumentException("Invalid record type");
        }

        int valueLength = recordLength
                -keyLength
                -Long.BYTES
                -StoreDefaults.CHAR_BYTE_SIZE
                -Integer.BYTES;

        if(recordType == RecordType.DELETE.getCode() && valueLength!=0){
            throw new IllegalArgumentException("Invalid record length");
        }

        byte[] valueBytes=null;

        if(recordType == RecordType.PUT.getCode()){
            valueBytes = new byte[valueLength];
            buffer.get(valueBytes);
        }

        String key = new String(keyBytes, StandardCharsets.UTF_8);
        return new Record(key, valueBytes, sequenceNumber, type);

    }
}
