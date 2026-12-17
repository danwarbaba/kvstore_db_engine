package com.kvstore.database.storage;


import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

public final class SSTable {
    private final String sstId;
    private final Path path;
    private FileIO fileIO;
    private SSTableState state = SSTableState.UNOPENED;

    public SSTable(String sstId, Path path){
        //Validations
        if (sstId == null) {throw new IllegalArgumentException("ssId cannot be null");}
        if(sstId.isBlank()){throw new IllegalArgumentException("ssId cannot be empty");}
        if(path == null){throw new IllegalArgumentException("path cannot be null");}

        //Assigning variables
        this.sstId = sstId;
        this.path = path;
    }

    public String getSSTId(){return this.sstId;}


    public BlockHandle writeMetaBlock(MetaBlock metaBlock) throws IOException {
        if (metaBlock==null) {
            throw new IllegalArgumentException("metaBlock cannot be null");
        }
        if (this.state!=SSTableState.WRITING) {
            throw new IllegalStateException(
                    "SSTable cannot be opened for writing in its current state."
            );
        }
        byte[] data = metaBlock.getData();
        if (data.length == 0) {
            throw new IllegalArgumentException("MetaBlock cannot be empty");
        }
        long offset=fileIO.write(data);
        return new BlockHandle(offset, data.length);
    }


    public BlockHandle writeMetaIndex(MetaIndex metaIndex) throws IOException {
        if(metaIndex == null) throw new NullPointerException("metaIndex cannot be null");
        if(this.state != SSTableState.WRITING ||
                metaIndex.getState()!=MetaIndexState.SEALED)
        {throw new IllegalStateException("SSTable cannot be opened for writing in its current state.");}

        byte[] data = new MetaIndexSerializer().encode(metaIndex);
        if(metaIndex.getMetaIndex().isEmpty())throw new IllegalArgumentException("MetaIndexBlock cannot be empty");

        long offset=fileIO.write(data);

        return new BlockHandle(offset, data.length);
    }

    public BlockHandle writeKeyPosition( Map<ByteArrayKey, RecordPosition> keyPositions) throws IOException {
        if(keyPositions==null) throw new NullPointerException("keyPositions cannot be null");
        KeyPositionSerializer serializer = new KeyPositionSerializer();

        byte[] data = serializer.encode(keyPositions);
        if(data.length == 0) {throw new IllegalArgumentException("keyPositions cannot be empty");}

        long offset = fileIO.write(data);


        return new BlockHandle(offset, data.length);
    }

    public BlockHandle writeIndexBlock(IndexBlock indexBlock) throws IOException {
        if (indexBlock == null) {throw new NullPointerException("indexBlock cannot be null");}
        if(this.state != SSTableState.WRITING ||
                indexBlock.getState()!=IndexBlockState.SEALED)
        {throw new IllegalStateException("SSTable cannot be opened for writing in its current state.");}

        byte[] data = new IndexBlockSerializer().encode(indexBlock);

        if(data.length == 0){throw new IllegalArgumentException("indexBlock cannot be empty");}

        long offset = fileIO.write(data);

        return new BlockHandle(offset, data.length);
    }


    public  void openForWriting()throws IOException{
        //Life Cycle checking
        if(this.state == SSTableState.UNOPENED){
            fileIO=new FileIO(path, OpenMode.CREATE);
            this.state = SSTableState.WRITING;
        }else{
            throw new IllegalStateException("SSTable cannot be opened for writing in its current state.");
        }
    }


    public BlockHandle writeDataBlock(DataBlock dataBlock) throws IOException {
        if(dataBlock == null){throw new IllegalArgumentException("dataBlock cannot be null");}
        if(this.state != SSTableState.WRITING || dataBlock.getState()!=DataBlockState.SEALED){
            throw new IllegalStateException("SSTable cannot be opened for writing in its current state.");
        }
        byte[] data=dataBlock.getData();

        if(data.length==0){
            throw new IllegalArgumentException("dataBlock.getData() cannot be empty");
        }

        long offset = fileIO.write(data);

        return new BlockHandle(offset,data.length);
    }

    public void openForReading()throws IOException{
        if(this.state == SSTableState.UNOPENED || this.state == SSTableState.FINALIZED){
            fileIO =new FileIO(path, OpenMode.READ);
            this.state = SSTableState.READING;
        }else{
            throw new IllegalStateException("state cannot be "+state.name()+"!");
        }
    }

    public void finalizeSSTable()throws IOException{
        if(state == SSTableState.WRITING){
            fileIO.close();
            state = SSTableState.FINALIZED;
        }else{
            throw new IllegalStateException("state cannot be "+state.name()+"!");
        }
    }

    public void close()throws IOException{
        if(this.state == SSTableState.READING) {
            fileIO.close();
            this.state = SSTableState.FINALIZED;
        }else{
            throw new IllegalStateException("state cannot be "+state.name()+"!");
        }
    }
    public boolean writeFooter(Footer footer) throws IOException {
        if(footer == null) {
            throw new IllegalArgumentException("footer cannot be null");
        }

        if(this.state != SSTableState.WRITING) {
            throw new IllegalStateException("SSTable cannot be opened for writing in its current state.");
        }
        byte[] data = footer.serialize();
        if(data.length != 40) {
            throw new IllegalArgumentException("Invalid Footer size.");
        }
        fileIO.write(data);
        return true;
    }


}