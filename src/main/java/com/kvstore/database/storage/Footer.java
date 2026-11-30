package com.kvstore.database.storage;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

public final class Footer {
    private final long magicNumber;
    private final BlockHandle metaIndexBlockHandle;
    private final BlockHandle indexBlockHandle;

    static Footer fromOwnedValue(long magicNumber,  BlockHandle metaIndexBlockHandle, BlockHandle indexBlockHandle){
        return new Footer(magicNumber, metaIndexBlockHandle, indexBlockHandle, false);//false: object copy
    }


    public Footer(long magicNumber,  BlockHandle metaIndexBlockHandle, BlockHandle indexBlockHandle){
        this(magicNumber,metaIndexBlockHandle, indexBlockHandle, true);

    }
    private Footer(long magicNumber,  BlockHandle metaIndexBlockHandle, BlockHandle indexBlockHandle, boolean bool) {
        //validations we see latter
        if(metaIndexBlockHandle==null || indexBlockHandle==null){
            throw new NullPointerException("Block Handle cannot be null");
        }

        Objects.requireNonNull( metaIndexBlockHandle );


        //assignment
        this.magicNumber = magicNumber;
        this.metaIndexBlockHandle = metaIndexBlockHandle;
        this.indexBlockHandle = indexBlockHandle;
    }


    @Override
    public boolean equals(Object obj) {
        if(!(obj instanceof Footer footer)){
            return false;
        }
        if(metaIndexBlockHandle.getOffset()!=footer.metaIndexBlockHandle.getOffset()
        || metaIndexBlockHandle.getSize()!=footer.metaIndexBlockHandle.getSize()
                || indexBlockHandle.getOffset()!=footer.indexBlockHandle.getOffset()
                || indexBlockHandle.getSize()!=footer.indexBlockHandle.getSize()
                || magicNumber!=footer.magicNumber
        ){return false;}

        return true;
    }
    @Override
    public int hashCode() {
        return Objects.hash(magicNumber,
                metaIndexBlockHandle.getOffset(),
                indexBlockHandle.getOffset(),
                indexBlockHandle.getSize(),
                metaIndexBlockHandle.getSize()
    );
    }

    public BlockHandle getMetaIndexBlockHandle() {
        return metaIndexBlockHandle;
    }

    public BlockHandle getIndexBlockHandle() {
        return indexBlockHandle;
    }

    public long getMagicNumber() {
        return magicNumber;
    }




    public byte[] serialize() {
        ByteBuffer buffer = ByteBuffer.allocate(40);
        buffer.order(ByteOrder.BIG_ENDIAN);

        buffer.putLong(magicNumber);

        buffer.putLong(metaIndexBlockHandle.getOffset());
        buffer.putLong(metaIndexBlockHandle.getSize());

        buffer.putLong(indexBlockHandle.getOffset());
        buffer.putLong(indexBlockHandle.getSize());

        return buffer.array();
    }



    public static Footer deserialize(byte[] data) {
        if (data == null || data.length != 40) {
            throw new IllegalArgumentException("Invalid Footer data.");
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.order(ByteOrder.BIG_ENDIAN);

        long magicNumber = buffer.getLong();

        long metaOffset = buffer.getLong();
        long metaSize = buffer.getLong();

        long indexOffset = buffer.getLong();
        long indexSize = buffer.getLong();

        BlockHandle metaHandle = new BlockHandle(metaOffset, metaSize);
        BlockHandle indexHandle = new BlockHandle(indexOffset, indexSize);

        return new Footer(magicNumber, metaHandle, indexHandle);
    }


}
