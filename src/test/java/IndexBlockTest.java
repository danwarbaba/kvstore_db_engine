
package com.kvstore.database.storage;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.NavigableMap;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class IndexBlockTest {

    private final IndexBlock indexBlock = new IndexBlock();
    private final IndexBlockCodec codec = new IndexBlockCodec();

    private final byte[] key1 = new byte[]{10, 20, 30};
    private final byte[] key2 = new byte[]{40, 50, 60};

    private final BlockHandle handle1 = new BlockHandle(100L, 200L);
    private final BlockHandle handle2 = new BlockHandle(300L, 400L);

    // 1. Initial state should be BUILDING
    @Test
    void shouldInitializeWithBuildingState() {
        assertEquals(IndexBlockState.BUILDING, indexBlock.getState());
    }

    // 2. Should add an entry
    @Test
    void shouldAddEntry() {
        indexBlock.add(key1, handle1);

        assertEquals(1, indexBlock.getEntries().size());
        assertTrue(indexBlock.get(key1).isPresent());
    }

    // 3. Should reject null key
    @Test
    void shouldRejectNullKey() {
        assertThrows(
                NullPointerException.class,
                () -> indexBlock.add(null, handle1)
        );
    }

    // 4. Should reject null handle
    @Test
    void shouldRejectNullHandle() {
        assertThrows(
                NullPointerException.class,
                () -> indexBlock.add(key1, null)
        );
    }

    // 5. Should reject empty key
    @Test
    void shouldRejectEmptyKey() {
        assertThrows(
                IllegalArgumentException.class,
                () -> indexBlock.add(new byte[0], handle1)
        );
    }

    // 6. Should reject duplicate keys
    @Test
    void shouldRejectDuplicateKeys() {
        indexBlock.add(key1, handle1);

        assertThrows(
                IllegalArgumentException.class,
                () -> indexBlock.add(key1.clone(), handle2)
        );
    }

    // 7. Should retrieve the correct handle
    @Test
    void shouldRetrieveCorrectHandle() {
        indexBlock.add(key1, handle1);

        Optional<BlockHandle> result = indexBlock.get(key1);

        assertTrue(result.isPresent());
        assertSame(handle1, result.get());
    }

    // 8. Should return empty for missing key
    @Test
    void shouldReturnEmptyForMissingKey() {
        assertTrue(indexBlock.get(key1).isEmpty());
    }

    // 9. Should defensively copy key during insertion
    @Test
    void shouldDefensivelyCopyKeyOnInsertion() {
        byte[] originalKey = key1.clone();

        indexBlock.add(originalKey, handle1);

        originalKey[0] = 99;

        assertTrue(indexBlock.get(key1).isPresent());
    }

    // 10. Should return an unmodifiable entries map
    @Test
    void shouldReturnUnmodifiableEntries() {
        indexBlock.add(key1, handle1);

        NavigableMap<byte[], BlockHandle> entries =
                indexBlock.getEntries();

        assertThrows(
                UnsupportedOperationException.class,
                () -> entries.put(key2, handle2)
        );
    }

    // 11. Should seal the IndexBlock
    @Test
    void shouldSealIndexBlock() {
        indexBlock.seal();

        assertEquals(IndexBlockState.SEALED, indexBlock.getState());
    }

    // 12. Should reject adding entries after sealing
    @Test
    void shouldRejectAdditionAfterSealing() {
        indexBlock.seal();

        assertThrows(
                IllegalStateException.class,
                () -> indexBlock.add(key1, handle1)
        );
    }

    // 13. Should encode an entry
    @Test
    void shouldEncodeEntry() {
        byte[] encoded = codec.encodeEntry(key1, handle1);

        assertEquals(
                Long.BYTES * 2 + key1.length,
                encoded.length
        );
    }

    // 14. Should decode an entry
    @Test
    void shouldDecodeEntry() {
        byte[] encoded = codec.encodeEntry(key1, handle1);

        IndexBlockCodec.DecodedEntry decoded =
                codec.decodeEntry(encoded);

        assertArrayEquals(key1, decoded.key());
        assertEquals(handle1.getOffset(), decoded.handle().getOffset());
        assertEquals(handle1.getSize(), decoded.handle().getSize());
    }

    // 15. Should reject null key during encoding
    @Test
    void shouldRejectNullKeyDuringEncoding() {
        assertThrows(
                NullPointerException.class,
                () -> codec.encodeEntry(null, handle1)
        );
    }

    // 16. Should reject null handle during encoding
    @Test
    void shouldRejectNullHandleDuringEncoding() {
        assertThrows(
                NullPointerException.class,
                () -> codec.encodeEntry(key1, null)
        );
    }

    // 17. Should reject empty key during encoding
    @Test
    void shouldRejectEmptyKeyDuringEncoding() {
        assertThrows(
                IllegalArgumentException.class,
                () -> codec.encodeEntry(new byte[0], handle1)
        );
    }

    // 18. Should reject null encoded data
    @Test
    void shouldRejectNullEncodedData() {
        assertThrows(
                NullPointerException.class,
                () -> codec.decodeEntry(null)
        );
    }

    // 19. Should reject incomplete encoded data
    @Test
    void shouldRejectIncompleteEncodedData() {
        assertThrows(
                IllegalArgumentException.class,
                () -> codec.decodeEntry(new byte[16])
        );
    }

    // 20. Should reject invalid handle values during decoding
    @Test
    void shouldRejectInvalidHandleDuringDecoding() {
        byte[] encoded = codec.encodeEntry(key1, handle1);

        // Invalid offset
        ByteBuffer.wrap(encoded)
                .order(ByteOrder.BIG_ENDIAN)
                .putLong(-1L);

        assertThrows(
                IllegalArgumentException.class,
                () -> codec.decodeEntry(encoded)
        );
    }
}
