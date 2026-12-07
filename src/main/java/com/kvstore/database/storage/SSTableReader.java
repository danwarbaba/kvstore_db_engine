package com.kvstore.database.storage;

import com.kvstore.database.utility.StoreDefaults;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.*;

public class SSTableReader {

    private final List<Path> paths;

    //It should need to have the paths of the files, so we need to
    // design the manifest file, such that we can retrieve the nan=mes according to levels
    // I am thinking is 000001.sst 1st digit represent the level->0, 100001->level-1. it will be
    // suited for the few databases, which the data will be stored less
    public SSTableReader(Path path) {
        if (path == null) throw new IllegalArgumentException("path cannot be null");
        if (!Files.isRegularFile(path)) throw new IllegalArgumentException("path is not a regular file");
        paths = new ArrayList<>();
        paths.add(path);
    }

    public Record get(byte[] key) throws IOException, NoSuchAlgorithmException {
        if(key == null) throw new NullPointerException("key cannot be null");
        if(key.length==0) throw new IllegalArgumentException("key length cannot be 0");

        Record record = null;

        for(Path path : paths) {
            Record r =  searchSStable(key, path);

            if(record==null) record=r;
            else{
                if(r!=null && r.getSequenceNumber()>record.getSequenceNumber()){
                    record=r;
                }
            }
        }

        return record;
    }

    private Record searchSStable(byte[] key, Path path)throws IOException,NoSuchAlgorithmException {
        if(key == null) throw new NullPointerException("key cannot be null");
        if(key.length==0) throw new IllegalArgumentException("key length cannot be 0");

        Record record=null;
        try(FileIO io = new FileIO(path, OpenMode.READ)){

            Footer footer  = getFooter(io);

            BlockHandle handle = getMetaIndexHandle(footer);
            validateBlockHandle(handle, io.getSize());
            MetaIndex metaIndex = getMetaIndex(io, handle);
            Map<String, byte[]> map =metaIndex.getMetaIndex();

            BlockHandle dataBlockHandle=null;

            ScalableBloomFilter scalableBloomFilter =null;
             if(map.containsKey("Blooming_Filter")){
                 byte[] bloomingFilterHandle =map.get("Blooming_Filter");
                 handle= new MetaIndexSerializer().decodeHandle(bloomingFilterHandle);
                 validateBlockHandle(handle, io.getSize());
                 scalableBloomFilter=getScalableFilter(io, handle);
             }
             if(scalableBloomFilter==null)throw new IOException("Blooming Filter has not been initialized");

             if(scalableBloomFilter.mightContain(key)){
                 handle=footer.getIndexBlockHandle();
                 validateBlockHandle(handle, io.getSize());
                 IndexBlock index =getIndexBlock(handle, io);
                 //DataBlock
                 Optional<Map.Entry<byte[],Map.Entry<Integer, BlockHandle>>> indexHandle = index.get(key);
                 if(indexHandle.isPresent()){
                     dataBlockHandle = indexHandle.get().getValue().getValue();
                     validateBlockHandle(dataBlockHandle, io.getSize());
                     if(dataBlockHandle.getSize() > StoreDefaults.MAX_DATABLOCK_SIZE)
                         throw new IOException("DataBlock exceeds maximum size");
                     int dataBlockKey = indexHandle.get().getValue().getKey();
                     String metadataKey = "key_position_" + dataBlockKey;
                     byte[] encodedHandle = map.get(metadataKey);
                     if (encodedHandle == null) throw new IOException("Metadata key not found");
                     handle = new MetaIndexSerializer().decodeHandle(encodedHandle);
                     validateBlockHandle(handle, io.getSize());

                     Map<ByteArrayKey, RecordPosition> positions = getKeyPositionMap(io, handle);

                     RecordPosition recordPosition=positions.get(new ByteArrayKey(key));

                     record = getRecord(io, recordPosition, dataBlockHandle);
                 }
             }
        }
        return record;
    }

    private Record getRecord(FileIO io, RecordPosition position, BlockHandle dataBlockHandle) throws IOException {
        if(position==null) return null;
        if(position.getOffset()<0)
            throw new IllegalArgumentException("position offset must be greater than or equal to zero");
        if(position.getLength()<=0)
            throw new IllegalArgumentException("position length must be greater than zero");
        if(position.getLength()>dataBlockHandle.getSize())
            throw new IllegalArgumentException("position length exceeds DataBlock size");
        if(position.getOffset()>dataBlockHandle.getSize()-position.getLength())
            throw new IllegalArgumentException("record exceeds DataBlock boundaries");
        if(position.getLength()>StoreDefaults.MAX_DATABLOCK_SIZE)
            throw new IllegalStateException("record size exceeds maximum read size");

        long offset = position.getOffset();
        int size = (int) position.getLength();
        byte[] bytes= io.read(offset+dataBlockHandle.getOffset(), size);
        if(bytes==null) throw new IOException("Invalid key position");

        RecordCodec codec = new RecordCodec();
        return codec.decoding(bytes);
    }


    private ScalableBloomFilter getScalableFilter(FileIO io, BlockHandle handle) throws IOException{
        if(handle==null) throw new NullPointerException("handle cannot be null");

        long offset = handle.getOffset();
        if(handle.getSize()>StoreDefaults.MAX_READ_SIZE){
            throw new IllegalStateException("handle size exceeds maximum size");

        }
        int size = (int) handle.getSize();
        byte[] bytes= io.read(offset, size);
        if(bytes==null) throw new IOException("Invalid key position");

        return ScalableBloomFilter.deserialize(bytes);
    }


    private Map<ByteArrayKey, RecordPosition> getKeyPositionMap(FileIO io, BlockHandle handle) throws IOException {
        if(handle==null) throw new NullPointerException("handle cannot be null");

        long offset = handle.getOffset();
        if(handle.getSize()>StoreDefaults.MAX_READ_SIZE){
            throw new IllegalStateException("handle size exceeds maximum size");

        }
        int size = (int) handle.getSize();
        byte[] bytes= io.read(offset, size);
        if(bytes==null) throw new IOException("Invalid key position");
        return  new KeyPositionSerializer().decode(bytes);
    }

    private IndexBlock getIndexBlock(BlockHandle handle, FileIO io) throws IOException {
        if(handle==null) throw new NullPointerException("handle cannot be null");

        long offset = handle.getOffset();
        if(handle.getSize()>StoreDefaults.MAX_READ_SIZE){
            throw new IllegalStateException("handle size exceeds maximum size");

        }
        int size = (int) handle.getSize();
        byte[] bytes= io.read(offset, size);
        if(bytes==null) throw new IOException("Invalid key position");
        return new IndexBlockSerializer().decode(bytes);
    }

    private MetaIndex getMetaIndex(FileIO io,BlockHandle handle) throws IOException {
        if(handle==null) throw new NullPointerException("handle cannot be null");

        long offset = handle.getOffset();
        if(handle.getSize()>StoreDefaults.MAX_READ_SIZE){
            throw new IllegalStateException("handle size exceeds maximum size");

        }
        int size = (int) handle.getSize();
        byte[] bytes= io.read(offset, size);
        if(bytes==null) throw new IOException("Invalid key position");

        return new MetaIndexSerializer().decode(bytes);
    }



    private BlockHandle getMetaIndexHandle(Footer footer) throws IOException {
        if(footer==null) throw new IllegalArgumentException("footer cannot be null");
        return footer.getMetaIndexBlockHandle();
    }

    private Footer getFooter(FileIO io) throws IOException {
        if(io==null) throw new IllegalArgumentException("io cannot be null");
        long size = io.getSize();
        if(size<40) throw new IllegalArgumentException("file size is less than 40");

        byte[] footerBytes = io.read(size-40, 40);
        if(footerBytes==null) throw new IOException("Failed to read footer");
        return  Footer.deserialize(footerBytes);
    }


    private void validateBlockHandle(BlockHandle handle,long fileSize) throws IOException {
        if(handle==null) throw new IOException("BlockHandle cannot be null");

        long offset=handle.getOffset();
        long size=handle.getSize();

        if(offset<0) throw new IOException("Invalid block offset");
        if(size<=0) throw new IOException("Invalid block size");
        if(size> StoreDefaults.MAX_READ_SIZE) throw new IOException("Block exceeds maximum size");
        if(offset>fileSize||size>fileSize-offset) throw new IOException("Block exceeds file boundaries");
        if(offset+size>fileSize-40) throw new IOException("Block overlaps Footer");
    }

    public void addPath(Path path) throws IOException {
        if(path==null) throw new NullPointerException("path cannot be null");
        if(path.toString().isBlank()) throw new IllegalArgumentException("path name cannot be blank");

        paths.add(path);
    }

}
