/* uses classlib -- Zip: the classlib's java.util.zip: CRC32 and Adler32,
 * Inflater on a zlib stream with dynamic Huffman blocks (made by zlib at
 * level 9) and on raw deflate, fed whole and in 7-byte pieces, round trips
 * through Deflater/Inflater, the deflater and inflater streams and GZIP,
 * CheckedInputStream, ZipEntry. Compressed sizes are not printed: ours
 * stores, the JDK's compresses. */
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.zip.Adler32;
import java.util.zip.CRC32;
import java.util.zip.CheckedInputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;
import java.util.zip.ZipEntry;

public class Zip {
    static final byte[] Z = { 120, -38, -19, -54, -55, 17, -128, 32, 16, 5, -47, 84, 126, 0, -106, -47, 112, -14, 38, 50, 40, 10, -114,
        -78, -72, 69, 47, 65, 120, -79, 106, -82, -35, 79, 77, -124, -67, -72, 97, -127, -114, 124, -82, -80, 124, 97, 46, 97, 75, -32,
        -125, 34, 114, -35, -66, 127, 110, 24, 30, 91, 40, -63, -126, 5, 127, -115, 59, 14, -102, -99, 65, -94, 88, 103, 3, -17, 108,
        38, 35, 93, -6, 63, -5, 11, -78, -16, 69, -111 };
    static final byte[] RAW = { 75, 76, 74, 78, 68, 69, 10, 25, -87, 57, 57, -7, -56, 36, 0 };

    static byte[] text() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++) sb.append("The quick brown fox jumps over the lazy dog. ");
        for (int i = 0; i < 30; i++) sb.append("Zomboid server, lifted. ");
        return sb.toString().getBytes();
    }

    static byte[] inflateAll(Inflater inf, byte[] z, int piece) throws DataFormatException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[100];
        int pos = 0;
        while (!inf.finished()) {
            if (inf.needsInput()) {
                int n = Math.min(piece, z.length - pos);
                if (n == 0) break;
                inf.setInput(z, pos, n);
                pos += n;
            }
            int k = inf.inflate(buf);
            out.write(buf, 0, k);
        }
        return out.toByteArray();
    }

    public static void main(String[] args) throws Exception {
        byte[] t = text();
        CRC32 crc = new CRC32();
        crc.update(t, 0, t.length);
        Adler32 ad = new Adler32();
        ad.update(t);
        System.out.println("CRC32 " + crc.getValue() + " Adler32 " + ad.getValue());
        crc.reset();
        crc.update('a');
        System.out.println("CRC32('a') " + Long.toHexString(crc.getValue()));

        byte[] whole = inflateAll(new Inflater(), Z, Z.length);
        System.out.println("inflate whole: " + whole.length + " " + Arrays.equals(whole, t));
        Inflater pieces = new Inflater();
        byte[] p7 = inflateAll(pieces, Z, 7);
        System.out.println("inflate in 7-byte pieces: " + p7.length + " " + Arrays.equals(p7, t) + " finished " + pieces.finished() + " remaining " + pieces.getRemaining());
        System.out.println("raw: " + new String(inflateAll(new Inflater(true), RAW, RAW.length)));

        try { new Inflater().inflate(new byte[10]); } catch (DataFormatException e) { System.out.println("no input: unexpected " + e); }
        Inflater bad = new Inflater();
        bad.setInput(new byte[] { 1, 2, 3, 4, 5 });
        try { bad.inflate(new byte[10]); } catch (DataFormatException e) { System.out.println("bad header: " + e.getMessage()); }

        byte[] big = new byte[200000];
        long seed = 12345;
        for (int i = 0; i < big.length; i++) { seed = seed * 6364136223846793005L + 1442695040888963407L; big[i] = (byte) ((seed >>> 33) % 20); }
        Deflater def = new Deflater(Deflater.BEST_COMPRESSION);
        def.setInput(big);
        def.finish();
        ByteArrayOutputStream zo = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        while (!def.finished()) zo.write(buf, 0, def.deflate(buf));
        System.out.println("Deflater: read " + def.getBytesRead() + " finished " + def.finished());
        byte[] back = inflateAll(new Inflater(), zo.toByteArray(), 1000);
        System.out.println("round trip: " + Arrays.equals(back, big));

        ByteArrayOutputStream so = new ByteArrayOutputStream();
        try (DeflaterOutputStream dos = new DeflaterOutputStream(so)) {
            for (int i = 0; i < big.length; i += 777) dos.write(big, i, Math.min(777, big.length - i));
        }
        ByteArrayOutputStream si = new ByteArrayOutputStream();
        try (InputStream iis = new InflaterInputStream(new ByteArrayInputStream(so.toByteArray()))) {
            int n;
            while ((n = iis.read(buf, 0, 1000)) > 0) si.write(buf, 0, n);
        }
        System.out.println("streams: " + Arrays.equals(si.toByteArray(), big));

        ByteArrayOutputStream go = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(go)) { gz.write(t); }
        byte[] g = go.toByteArray();
        System.out.println("gzip magic: " + (g[0] & 0xff) + " " + (g[1] & 0xff) + " method " + g[2]);
        ByteArrayOutputStream gi = new ByteArrayOutputStream();
        try (GZIPInputStream gis = new GZIPInputStream(new ByteArrayInputStream(g))) {
            int n;
            while ((n = gis.read(buf)) > 0) gi.write(buf, 0, n);
        }
        System.out.println("gzip round trip: " + Arrays.equals(gi.toByteArray(), t));

        CheckedInputStream cis = new CheckedInputStream(new ByteArrayInputStream(t), new CRC32());
        while (cis.read(buf) > 0) { }
        System.out.println("CheckedInputStream: " + cis.getChecksum().getValue());

        ZipEntry e = new ZipEntry("dir/file.txt");
        e.setTime(1000000000000L);
        e.setMethod(ZipEntry.DEFLATED);
        e.setSize(t.length);
        e.setExtra(new byte[] { 1, 2 });
        ZipEntry c = (ZipEntry) e.clone();
        System.out.println("ZipEntry: " + c.getName() + " " + c.getMethod() + " " + c.getSize() + " " + c.getExtra().length + " dir " + c.isDirectory() + " " + new ZipEntry("d/").isDirectory() + " crc " + c.getCrc());
    }
}
