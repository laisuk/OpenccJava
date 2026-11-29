package openccjavawasm;

import java.io.InputStream;

/** Reads TeaVM's padded, standard Base64 resource literals without intermediate arrays. */
final class EmbeddedResourceStream extends InputStream {
    private static final byte[] SEXTETS = new byte[128];

    static {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        for (int i = 0; i < alphabet.length(); i++) {
            SEXTETS[alphabet.charAt(i)] = (byte) i;
        }
    }

    private final String encoded;
    private final int size;
    private int position;
    private int mark;

    private EmbeddedResourceStream(String encoded) {
        this.encoded = encoded;
        int length = encoded.length();
        int padding = length == 0 || encoded.charAt(length - 1) != '=' ? 0
                : encoded.charAt(length - 2) != '=' ? 1 : 2;
        size = (length / 4) * 3 - padding;
    }

    /** An independent stream for each lookup, or null for a missing resource. */
    static InputStream open(String encoded) {
        return encoded == null ? null : new EmbeddedResourceStream(encoded);
    }

    @Override
    public int read() {
        if (position == size) return -1;
        int index = (position / 3) * 4;
        int part = position++ % 3;
        return ((sextet(index + part) << (2 + part * 2))
                | (sextet(index + part + 1) >>> (4 - part * 2))) & 0xff;
    }

    @Override
    public int read(byte[] destination, int offset, int length) {
        if (offset < 0 || length < 0 || length > destination.length - offset) {
            throw new IndexOutOfBoundsException();
        }
        if (length == 0) return 0;
        int count = Math.min(length, available());
        if (count == 0) return -1;
        decode(destination, offset, count);
        position += count;
        return count;
    }

    /** Writes directly to the caller's buffer, including partial Base64 groups at either end. */
    private void decode(byte[] destination, int offset, int count) {
        int index = (position / 3) * 4;
        int skip = position % 3;
        int end = offset + count;
        while (offset < end) {
            int a = sextet(index++);
            int b = sextet(index++);
            int c = sextet(index++);
            int d = sextet(index++);
            if (skip == 0) destination[offset++] = (byte) ((a << 2) | (b >>> 4));
            if (skip < 2 && offset < end) destination[offset++] = (byte) ((b << 4) | (c >>> 2));
            if (offset < end) destination[offset++] = (byte) ((c << 6) | d);
            skip = 0;
        }
    }

    private int sextet(int index) {
        // The generator supplies valid ASCII Base64. Padding has a zero table entry.
        return SEXTETS[encoded.charAt(index)];
    }

    @Override
    public int available() {
        return size - position;
    }

    @Override
    public long skip(long count) {
        int skipped = (int) Math.max(0, Math.min(count, available()));
        position += skipped;
        return skipped;
    }

    @Override
    public boolean markSupported() {
        return true;
    }

    @Override
    public void mark(int readLimit) {
        mark = position;
    }

    @Override
    public void reset() {
        position = mark;
    }
}
