package com.kvstore.database.storage;

public enum SSTableState {
    UNOPENED
    ,WRITING
    ,FINALIZED
    ,READING
    ,FAILED;
}
