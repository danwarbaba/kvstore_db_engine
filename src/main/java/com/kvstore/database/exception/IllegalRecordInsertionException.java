package com.kvstore.database.exception;

public class IllegalRecordInsertionException extends IllegalStateException {
    public IllegalRecordInsertionException(String message) {
        super(message);
    }
}
