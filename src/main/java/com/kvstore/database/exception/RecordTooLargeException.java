package com.kvstore.database.exception;

import java.nio.BufferOverflowException;

public class RecordTooLargeException extends RuntimeException {
    public RecordTooLargeException() {
        super();
    }
}
