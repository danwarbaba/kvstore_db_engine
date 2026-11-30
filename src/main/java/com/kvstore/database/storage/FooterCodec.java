
package com.kvstore.database.storage;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class FooterCodec {

    private static final int FOOTER_SIZE = 40;

    private FooterCodec() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static byte[] encode(Footer footer) {
        ByteBuffer buffer = ByteBuffer.allocate(FOOTER_SIZE)
                .order(ByteOrder.BIG_ENDIAN);

        buffer.putLong(footer.getMetaIndexBlockHandle().getOffset());
        buffer.putLong(footer.getMetaIndexBlockHandle().getSize());

        buffer.putLong(footer.getIndexBlockHandle().getOffset());
        buffer.putLong(footer.getIndexBlockHandle().getSize());

        buffer.putLong(footer.getMagicNumber());

        return buffer.array();
    }

    public static Footer decode(byte[] bytes) {
        if (bytes == null || bytes.length != FOOTER_SIZE) {
            throw new IllegalArgumentException("Invalid Footer size");
        }

        ByteBuffer buffer = ByteBuffer.wrap(bytes)
                .order(ByteOrder.BIG_ENDIAN);

        long metaIndexOffset = buffer.getLong();
        long metaIndexSize = buffer.getLong();

        long indexOffset = buffer.getLong();
        long indexSize = buffer.getLong();

        long magicNumber = buffer.getLong();

        BlockHandle metaIndexHandle =
                new BlockHandle(metaIndexOffset, metaIndexSize);

        BlockHandle indexHandle =
                new BlockHandle(indexOffset, indexSize);
        return Footer.fromOwnedValue(magicNumber, metaIndexHandle, indexHandle);

    }
}
