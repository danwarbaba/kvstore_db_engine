import com.kvstore.database.storage.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import com.kvstore.database.storage.Record;

import static org.junit.jupiter.api.Assertions.*;

class SSTableIntegrationTest {

    private static final long MAGIC_NUMBER = 0x4B56535441424C45L;

    @TempDir
    Path tempDir;

    private byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private byte[] encodeHandle(BlockHandle handle) {
        return ByteBuffer.allocate(Long.BYTES * 2)
                .putLong(handle.getOffset())
                .putLong(handle.getSize())
                .array();
    }

    /*
     * Creates a complete SSTable file for SSTableReader.
     *
     * File layout:
     * DataBlocks
     * BloomFilter
     * KeyPosition metadata blocks
     * MetaIndex
     * IndexBlock
     * Footer
     */
    private Path createReaderFixture() throws Exception {

        Path path = tempDir.resolve("reader-test.sst");

        RecordCodec codec = new RecordCodec();

        Record apple = new Record(
                "apple", bytes("red"), 1, RecordType.PUT
        );

        Record banana = new Record(
                "banana", null, 2, RecordType.DELETE
        );

        Record mango = new Record(
                "mango", bytes("orange"), 3, RecordType.PUT
        );

        Record zebra = new Record(
                "zebra", bytes("black"), 4, RecordType.PUT
        );

        DataBlock firstBlock = new DataBlock();
        DataBlock secondBlock = new DataBlock();

        ScalableBloomFilter bloomFilter =
                new ScalableBloomFilter(10, 5);

        firstBlock.addRecord(codec.encoding(apple), bytes("apple"));
        firstBlock.addRecord(codec.encoding(banana), bytes("banana"));

        secondBlock.addRecord(codec.encoding(mango), bytes("mango"));
        secondBlock.addRecord(codec.encoding(zebra), bytes("zebra"));

        bloomFilter.add(bytes("apple"));
        bloomFilter.add(bytes("banana"));
        bloomFilter.add(bytes("mango"));
        bloomFilter.add(bytes("zebra"));

        firstBlock.seal();
        secondBlock.seal();

        try (FileIO io = new FileIO(path, OpenMode.CREATE)) {

            // 1. Write DataBlocks
            byte[] firstData = firstBlock.getData();
            byte[] secondData = secondBlock.getData();

            BlockHandle firstDataHandle = new BlockHandle(
                    io.write(firstData), firstData.length
            );

            BlockHandle secondDataHandle = new BlockHandle(
                    io.write(secondData), secondData.length
            );

            // 2. Write BloomFilter
            byte[] bloomData = bloomFilter.serialize();

            BlockHandle bloomHandle = new BlockHandle(
                    io.write(bloomData), bloomData.length
            );

            // 3. Create KeyPosition metadata for DataBlock 0
            Map<ByteArrayKey, RecordPosition> firstPositions =
                    new HashMap<>();

            firstPositions.put(
                    new ByteArrayKey(bytes("apple")),
                    firstBlock.getRecordPosition(bytes("apple"))
            );

            firstPositions.put(
                    new ByteArrayKey(bytes("banana")),
                    firstBlock.getRecordPosition(bytes("banana"))
            );

            // 4. Create KeyPosition metadata for DataBlock 1
            Map<ByteArrayKey, RecordPosition> secondPositions =
                    new HashMap<>();

            secondPositions.put(
                    new ByteArrayKey(bytes("mango")),
                    secondBlock.getRecordPosition(bytes("mango"))
            );

            secondPositions.put(
                    new ByteArrayKey(bytes("zebra")),
                    secondBlock.getRecordPosition(bytes("zebra"))
            );

            KeyPositionSerializer keyPositionSerializer =
                    new KeyPositionSerializer();

            byte[] firstPositionData =
                    keyPositionSerializer.encode(firstPositions);

            byte[] secondPositionData =
                    keyPositionSerializer.encode(secondPositions);

            BlockHandle firstPositionHandle = new BlockHandle(
                    io.write(firstPositionData),
                    firstPositionData.length
            );

            BlockHandle secondPositionHandle = new BlockHandle(
                    io.write(secondPositionData),
                    secondPositionData.length
            );

            // 5. Build MetaIndex
            MetaIndex metaIndex = new MetaIndex();

            metaIndex.addEntry(
                    "Blooming_Filter",
                    encodeHandle(bloomHandle)
            );

            metaIndex.addEntry(
                    "key_position_0",
                    encodeHandle(firstPositionHandle)
            );

            metaIndex.addEntry(
                    "key_position_1",
                    encodeHandle(secondPositionHandle)
            );

            metaIndex.seal();

            byte[] metaIndexData =
                    new MetaIndexSerializer().encode(metaIndex);

            BlockHandle metaIndexHandle = new BlockHandle(
                    io.write(metaIndexData),
                    metaIndexData.length
            );

            // 6. Build IndexBlock
            IndexBlock indexBlock = new IndexBlock();

            indexBlock.add(
                    bytes("apple"),
                    0,
                    firstDataHandle
            );

            indexBlock.add(
                    bytes("mango"),
                    1,
                    secondDataHandle
            );

            indexBlock.seal();

            byte[] indexData =
                    new IndexBlockSerializer().encode(indexBlock);

            BlockHandle indexHandle = new BlockHandle(
                    io.write(indexData),
                    indexData.length
            );

            // 7. Write Footer
            Footer footer = new Footer(
                    MAGIC_NUMBER,
                    metaIndexHandle,
                    indexHandle
            );

            io.write(footer.serialize());
        }

        return path;
    }

    @Test
    void readerShouldReadRecordsFromMultipleDataBlocks()
            throws Exception {

        Path path = createReaderFixture();

        SSTableReader reader = new SSTableReader(path);

        Record apple = reader.searchSStable(bytes("apple"));
        Record mango = reader.searchSStable(bytes("mango"));
        Record zebra = reader.searchSStable(bytes("zebra"));

        assertNotNull(apple);
        assertNotNull(mango);
        assertNotNull(zebra);

        assertEquals("apple", apple.getKey());
        assertEquals("mango", mango.getKey());
        assertEquals("zebra", zebra.getKey());

        assertArrayEquals(bytes("red"), apple.getValue());
        assertArrayEquals(bytes("orange"), mango.getValue());
        assertArrayEquals(bytes("black"), zebra.getValue());
    }

    @Test
    void readerShouldHandleRecordAtOffsetZero() throws Exception {

        Path path = createReaderFixture();

        SSTableReader reader = new SSTableReader(path);

        Record record = reader.searchSStable(bytes("apple"));

        assertNotNull(record);
        assertEquals("apple", record.getKey());
        assertEquals(1, record.getSequenceNumber());
    }

    @Test
    void readerShouldReturnDeleteRecord() throws Exception {

        Path path = createReaderFixture();

        SSTableReader reader = new SSTableReader(path);

        Record record = reader.searchSStable(bytes("banana"));

        assertNotNull(record);
        assertEquals(RecordType.DELETE, record.getType());
        assertNull(record.getValue());
        assertEquals(2, record.getSequenceNumber());
    }

    @Test
    void readerShouldReturnNullForMissingKeys() throws Exception {

        Path path = createReaderFixture();

        SSTableReader reader = new SSTableReader(path);

        assertNull(reader.searchSStable(bytes("aardvark")));
        assertNull(reader.searchSStable(bytes("blueberry")));
        assertNull(reader.searchSStable(bytes("zzzzzz")));
    }

    @Test
    void recordCodecShouldRoundTripPutAndDeleteRecords()
            throws Exception {

        RecordCodec codec = new RecordCodec();

        Record put = new Record(
                "apple", bytes("red"), 10, RecordType.PUT
        );

        Record decodedPut = codec.decoding(codec.encoding(put));

        assertEquals(put.getKey(), decodedPut.getKey());
        assertEquals(put.getSequenceNumber(),
                decodedPut.getSequenceNumber());
        assertEquals(put.getType(), decodedPut.getType());
        assertArrayEquals(put.getValue(), decodedPut.getValue());

        Record delete = new Record(
                "banana", null, 20, RecordType.DELETE
        );

        Record decodedDelete =
                codec.decoding(codec.encoding(delete));

        assertEquals(delete.getKey(), decodedDelete.getKey());
        assertEquals(delete.getSequenceNumber(),
                decodedDelete.getSequenceNumber());
        assertEquals(RecordType.DELETE, decodedDelete.getType());
        assertNull(decodedDelete.getValue());
    }

    @Test
    void keyPositionSerializerShouldRoundTrip()
            throws Exception {

        Map<ByteArrayKey, RecordPosition> positions =
                new HashMap<>();

        positions.put(
                new ByteArrayKey(bytes("apple")),
                new RecordPosition(0, 25)
        );

        positions.put(
                new ByteArrayKey(bytes("banana")),
                new RecordPosition(25, 30)
        );

        KeyPositionSerializer serializer =
                new KeyPositionSerializer();

        byte[] encoded = serializer.encode(positions);

        Map<ByteArrayKey, RecordPosition> decoded =
                serializer.decode(encoded);

        RecordPosition applePosition =
                decoded.get(new ByteArrayKey(bytes("apple")));

        RecordPosition bananaPosition =
                decoded.get(new ByteArrayKey(bytes("banana")));

        assertNotNull(applePosition);
        assertNotNull(bananaPosition);

        assertEquals(0, applePosition.getOffset());
        assertEquals(25, applePosition.getLength());

        assertEquals(25, bananaPosition.getOffset());
        assertEquals(30, bananaPosition.getLength());
    }

    @Test
    void bloomFilterShouldRoundTrip() throws Exception {

        ScalableBloomFilter original =
                new ScalableBloomFilter(10, 5);

        original.add(bytes("apple"));
        original.add(bytes("banana"));
        original.add(bytes("mango"));

        byte[] encoded = original.serialize();

        ScalableBloomFilter decoded =
                ScalableBloomFilter.deserialize(encoded);

        assertTrue(decoded.mightContain(bytes("apple")));
        assertTrue(decoded.mightContain(bytes("banana")));
        assertTrue(decoded.mightContain(bytes("mango")));
    }

    @Test
    void metaIndexShouldRoundTrip() {

        MetaIndex original = new MetaIndex();

        BlockHandle handle = new BlockHandle(100, 50);

        original.addEntry(
                "Blooming_Filter",
                encodeHandle(handle)
        );

        original.seal();

        MetaIndexSerializer serializer =
                new MetaIndexSerializer();

        byte[] encoded = serializer.encode(original);

        MetaIndex decoded = serializer.decode(encoded);

        byte[] decodedHandleBytes =
                decoded.getEntry("Blooming_Filter").orElseThrow();

        BlockHandle decodedHandle =
                serializer.decodeHandle(decodedHandleBytes);

        assertEquals(handle, decodedHandle);
    }

    @Test
    void indexBlockShouldRoundTrip() {

        IndexBlock original = new IndexBlock();

        original.add(
                bytes("apple"),
                0,
                new BlockHandle(100, 50)
        );

        original.add(
                bytes("mango"),
                1,
                new BlockHandle(200, 60)
        );

        original.seal();

        IndexBlockSerializer serializer =
                new IndexBlockSerializer();

        byte[] encoded = serializer.encode(original);

        IndexBlock decoded = serializer.decode(encoded);

        assertEquals(
                0,
                decoded.get(bytes("apple"))
                        .orElseThrow()
                        .getValue()
                        .getKey()
        );

        assertEquals(
                1,
                decoded.get(bytes("mango"))
                        .orElseThrow()
                        .getValue()
                        .getKey()
        );
    }

    @Test
    void footerShouldRoundTrip() {

        Footer original = new Footer(
                MAGIC_NUMBER,
                new BlockHandle(100, 50),
                new BlockHandle(200, 60)
        );

        Footer decoded = Footer.deserialize(original.serialize());

        assertEquals(original, decoded);
    }

    @Test
    void readerShouldRejectCorruptedFooter() throws Exception {

        Path path = tempDir.resolve("corrupted.sst");

        // 40 zero bytes cannot represent valid BlockHandles.
        Files.write(path, new byte[40]);

        SSTableReader reader = new SSTableReader(path);

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.searchSStable(bytes("apple"))
        );
    }

    @Test
    void sstableWriterShouldWriteSupportedBlocksAndFinalize()
            throws Exception {

        Path path = tempDir.resolve("writer-test.sst");

        SSTable sstable = new SSTable("test-1", path);

        Record record = new Record(
                "apple", bytes("red"), 1, RecordType.PUT
        );

        RecordCodec codec = new RecordCodec();

        DataBlock dataBlock = new DataBlock();

        dataBlock.addRecord(
                codec.encoding(record),
                bytes("apple")
        );

        dataBlock.seal();

        ScalableBloomFilter bloomFilter =
                new ScalableBloomFilter(10, 5);

        bloomFilter.add(bytes("apple"));

        MetaBlock metaBlock = new MetaBlock(bloomFilter);

        sstable.openForWriting();

        BlockHandle dataHandle =
                sstable.writeDataBlock(dataBlock);

        BlockHandle bloomHandle =
                sstable.writeMetaBlock(metaBlock);

        MetaIndex metaIndex = new MetaIndex();

        metaIndex.addEntry(
                "Blooming_Filter",
                encodeHandle(bloomHandle)
        );

        metaIndex.seal();

        BlockHandle metaIndexHandle =
                sstable.writeMetaIndex(metaIndex);

        IndexBlock indexBlock = new IndexBlock();

        indexBlock.add(
                bytes("apple"),
                0,
                dataHandle
        );

        indexBlock.seal();

        BlockHandle indexHandle =
                sstable.writeIndexBlock(indexBlock);

        Footer footer = new Footer(
                MAGIC_NUMBER,
                metaIndexHandle,
                indexHandle
        );

        assertTrue(sstable.writeFooter(footer));

        sstable.finalizeSSTable();

        assertTrue(Files.exists(path));
        assertTrue(Files.size(path) > 40);

        assertThrows(
                IllegalStateException.class,
                () -> sstable.writeDataBlock(dataBlock)
        );

        // Verify the finalized file can be opened for reading.
        sstable.openForReading();
        sstable.close();
    }
}
