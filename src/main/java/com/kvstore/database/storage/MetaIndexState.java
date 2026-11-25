package com.kvstore.database.storage;

public enum MetaIndexState {
    BUILDING('B'), SEALED('S');
    private final char mode;
    MetaIndexState(char mode) {
        this.mode = mode;
    }
    public char getMode() {
        return mode;
    }
}
