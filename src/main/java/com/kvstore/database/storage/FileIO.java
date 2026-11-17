package com.kvstore.database.storage;

import com.kvstore.database.utility.StoreDefaults;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

public class FileIO implements AutoCloseable {
    private final FileChannel fileChannel;

    public FileIO(String path, OpenMode openMode)throws IOException{
        //validation
        if(path == null) throw new NullPointerException("path can not be null");
        if(openMode==null) throw new NullPointerException("openMode can not be null");
        if(path.isEmpty()) throw new IllegalArgumentException("path is empty");
        Path filePath=Path.of(path);


        //Creation
        if(openMode == OpenMode.CREATE){
            StandardOpenOption[] options = {
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE};

            fileChannel = FileChannel.open(filePath, options);
        }
        else if(openMode == OpenMode.READ) {
            StandardOpenOption[] options = {
                    StandardOpenOption.READ};
            fileChannel = FileChannel.open(filePath, options);
        }else{
            throw new IllegalArgumentException("openMode not supported");
        }
    }

    /*
    * Write() is used write the data into the SSTable files.
    * It doesn't handle the designing other parts
    * SSTable structure or the metadata
    */
    public long write(byte[] data) throws IOException{
        if(data == null) throw new NullPointerException("data can not be null");
        if(data.length <= 0) throw new IllegalArgumentException("data is empty");
        if(data.length > StoreDefaults.MAX_WRITE_SIZE) throw new IllegalArgumentException("data exceeds maximum size");

        long offset = fileChannel.size();
        long writePosition=offset;

        ByteBuffer byteBuffer = ByteBuffer.wrap(data);
        while(byteBuffer.hasRemaining()) {
            int bytesWritten = fileChannel.write(byteBuffer, writePosition);
            if(bytesWritten==0) continue;
            writePosition+=bytesWritten;
        }

        //We return the offset such that SSTManager can design the MetaData of the Data Blocks
        //If we didn't send the offset then it couldn't find the exact information where DataBlock starts,
        // so we decided to return the offset rather than void to maintain the MetaData and index blocks
        return offset;
    }


    public byte[] read(long position, int length) throws IOException{
        if(length<=0) throw new IllegalArgumentException("length is empty");
        if(position<0) throw new IllegalArgumentException("position is negative");
        if(length > StoreDefaults.MAX_READ_SIZE) throw new IllegalArgumentException("length exceeds maximum size");

        long fileSize=fileChannel.size();
        if (position > fileSize - length)
            throw new IllegalArgumentException("Requested range exceeds file size");

        byte[] bytes = new byte[length];
        ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);

        while(byteBuffer.hasRemaining()) {
                int bytesRead = fileChannel.read(byteBuffer, position);
                if(bytesRead==-1) throw new EOFException("Buffer underflow");
                position+=bytesRead;
        }

        return byteBuffer.array();
    }

    @Override
    public void close() throws IOException {
        fileChannel.close();
    }


}
