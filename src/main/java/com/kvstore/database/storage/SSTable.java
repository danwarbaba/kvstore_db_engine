package com.kvstore.database.storage;


import java.io.IOException;
import java.nio.file.Path;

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

    public  void openForWriting()throws IOException{
        //Life Cycle checking
        if(this.state == SSTableState.UNOPENED){
            fileIO=new FileIO(path, OpenMode.CREATE);
            this.state = SSTableState.WRITING;
        }else{
            throw new IllegalStateException("SSTable cannot be opened for writing in its current state.");
        }
        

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




}
