package com.kvstore.database.storage;

import java.io.IOException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;

public class FlushOperation {
    public void flush(MemTable table, String id, Path path) throws IOException, NoSuchAlgorithmException {
        //validations
        if(id == null)throw new NullPointerException("id cannot be null.");
        if(path == null)throw new NullPointerException("path cannot be null.");
        if (table == null)throw new NullPointerException("MemTable cannot be null");
        if(id.isBlank())throw new IllegalArgumentException("id cannot be blank.");
        if(table.getState()!=MemTableState.IMMUTABLE) throw new IllegalStateException("Illegal State for flushing");

        //flushing
        SSTable ssTable = new SSTable(id, path);
        ssTable.openForWriting();

        ScalableBloomFilter bloomFilter=new ScalableBloomFilter(table.getNoOfKeys(), 8);

        IndexBlock indexBlock=new IndexBlock();//index block for maintain every key

        MetaIndex metaIndex=new MetaIndex();//meta index block, maintaining filters

        List<DataBlock> blocks = table.getDataBlocks();


        MetaIndexSerializer serializer = new MetaIndexSerializer();
        //for key Position filter
        byte[] positionHandle=null;

        for(int i=0;i<blocks.size();i++){
            DataBlock block = blocks.get(i);

            //DataBlock Writing
            BlockHandle handle = ssTable.writeDataBlock(block);
            indexBlock.add(block.getFirstKey(),i+1, handle);

            //adding the keys to bloomingfilter
            addToFilter(bloomFilter,block);

            //key position filter take cares
           BlockHandle keyPositionHandle = ssTable.writeKeyPosition(block.getKeyPosition());
           positionHandle = serializer.encodeHandle(keyPositionHandle);
           metaIndex.addEntry("key_position_"+(i+1), positionHandle);

        }



        MetaBlock metaBlock=new MetaBlock(bloomFilter);
        BlockHandle metaHandle = ssTable.writeMetaBlock(metaBlock);
        metaIndex.addEntry("Blooming_Filter",serializer.encodeHandle(metaHandle));


        //seal the blocks
        indexBlock.seal();
        metaIndex.seal();


        //Finished the Index, MetaIndex, and Footer jobs
        BlockHandle metaIndexHandle=ssTable.writeMetaIndex(metaIndex);
        BlockHandle indexHandle = ssTable.writeIndexBlock(indexBlock);
        Footer footer =new Footer(199988/*Magic number needs to be provided*/
                ,metaIndexHandle, indexHandle);




        if(!ssTable.writeFooter(footer)){
            throw new IOException("Failed to write footer");
        }
        ssTable.finalizeSSTable();

    }

    private void addToFilter(ScalableBloomFilter filter, DataBlock block) throws NoSuchAlgorithmException {
        for(Map.Entry<ByteArrayKey, RecordPosition> entry: block.getKeyPosition().entrySet()){
            filter.add(entry.getKey().getKey());
        }
    }

}
