package com.kvstore.database.storage;

public enum RecordType {
    PUT('P'),
    DELETE('D');
    private final char code;
    RecordType(char code){
        this.code = code;
    }

    public char getCode() {
        return code;
    }
}
