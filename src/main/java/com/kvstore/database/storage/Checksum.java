package com.kvstore.database.storage;

import java.util.zip.CRC32C;

/**
 * Purpose: Data integrity verification.
 * Algorithm: CRC32C
 */
public class Checksum {

    public long calculateChecksum(byte[] check) {
        CRC32C crc = new CRC32C();
        crc.update(check);

        return crc.getValue();
    }

    public boolean verifyChecksum(byte[] data, long expectedChecksum) {
        CRC32C crc = new CRC32C();
        crc.update(data);
        return crc.getValue()==expectedChecksum;
    }

}
