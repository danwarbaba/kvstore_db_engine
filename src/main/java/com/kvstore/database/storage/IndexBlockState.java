package com.kvstore.database.storage;

public enum IndexBlockState {
    BUILDING('B'),
    SEALED('A');
    private final char value;
    IndexBlockState(char value) {
        this.value = value;
    }
    public  char getValue() {
        return value;
    }
}
