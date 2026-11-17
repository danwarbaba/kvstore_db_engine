package com.kvstore.database.storage;

public enum OpenMode {
    CREATE('C'),
    READ('R');

    private final char code;
    OpenMode(char code){
        this.code = code;
    }

    public char getCode(){
        return code;
    }
}
