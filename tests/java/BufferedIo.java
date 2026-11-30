/* uses classlib -- BufferedIo: the classlib's StringReader, buffered streams
 * and writers, OutputStreamWriter's encodings, CharArrayWriter, PrintWriter
 * on a stream and UncheckedIOException. */
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.CharArrayWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public class BufferedIo {
    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new StringReader("one\ntwo\r\nthree\rfour"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append('[').append(line).append(']');
        System.out.println("lines: " + sb);

        StringReader sr = new StringReader("abcdef");
        char[] c = new char[4];
        int n = sr.read(c, 0, 4);
        sr.mark(0);
        System.out.println("StringReader: " + n + " " + new String(c, 0, n) + " skip " + sr.skip(1) + " next " + (char) sr.read());
        sr.reset();
        System.out.println("reset: " + (char) sr.read() + " end " + sr.read(c, 0, 4) + " " + sr.read());
        sr.close();
        try { sr.read(); } catch (IOException e) { System.out.println("closed: " + e.getMessage()); }

        StringWriter sw = new StringWriter(16);
        BufferedWriter bw = new BufferedWriter(sw, 4);
        bw.write("hello");
        bw.write(' ');
        bw.write("buffered world".toCharArray(), 0, 8);
        bw.newLine();
        bw.write("tail", 1, 3);
        bw.flush();
        System.out.println("BufferedWriter: " + sw.toString().replace(System.lineSeparator(), "|"));

        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        BufferedOutputStream bos = new BufferedOutputStream(bout, 8);
        for (int i = 0; i < 5; i++) bos.write('a' + i);
        System.out.println("before flush: " + bout.size());
        bos.write("0123456789".getBytes(), 2, 6);
        bos.write(new byte[20]);
        bos.flush();
        System.out.println("BufferedOutputStream: " + bout.size() + " " + new String(bout.toByteArray(), 0, 11));

        String text = "héllo € 𝄞!";
        ByteArrayOutputStream u8 = new ByteArrayOutputStream();
        OutputStreamWriter w = new OutputStreamWriter(u8, StandardCharsets.UTF_8);
        w.write(text);
        w.flush();
        byte[] b = u8.toByteArray();
        StringBuilder hex = new StringBuilder();
        for (byte x : b) hex.append(String.format("%02x", x & 0xff));
        System.out.println("UTF-8: " + b.length + " " + hex);
        System.out.println(String.format("widths: [%5d][%-4s][%07.2f][%,d][%.3s][%3x][%-6b]", 42, "ab", -3.14159, 1234567, "abcdef", 255, true));
        ByteArrayOutputStream l1 = new ByteArrayOutputStream();
        OutputStreamWriter w1 = new OutputStreamWriter(l1, "ISO-8859-1");
        w1.write("café €");
        w1.close();
        System.out.println("Latin-1: " + l1.size() + " " + (l1.toByteArray()[3] & 0xff) + " " + (char) l1.toByteArray()[5]);

        byte[] data = new byte[100];
        for (int i = 0; i < data.length; i++) data[i] = (byte) i;
        BufferedInputStream bis = new BufferedInputStream(new ByteArrayInputStream(data), 16);
        System.out.println("BufferedInputStream: " + bis.read() + " " + bis.read() + " markSupported " + bis.markSupported());
        bis.mark(40);
        byte[] chunk = new byte[30];
        int got = bis.read(chunk, 0, 30);
        bis.reset();
        System.out.println("mark/reset: read " + got + " last " + chunk[got - 1] + " again " + bis.read() + " skip " + bis.skip(10) + " then " + bis.read());
        int total = 0, r;
        while ((r = bis.read(chunk)) > 0) total += r;
        System.out.println("rest: " + total + " eof " + bis.read() + " available " + bis.available());
        bis.close();
        try { bis.read(); } catch (IOException e) { System.out.println("closed: " + e.getMessage()); }

        CharArrayWriter caw = new CharArrayWriter();
        caw.write("chars");
        caw.write('!');
        caw.append("?");
        System.out.println("CharArrayWriter: " + caw + " " + caw.size() + " " + caw.toCharArray().length);
        caw.reset();
        System.out.println("reset: [" + caw + "]");

        ByteArrayOutputStream pout = new ByteArrayOutputStream();
        PrintWriter pw = new PrintWriter(pout);
        pw.print("x=");
        pw.println(42);
        pw.flush();
        System.out.println("PrintWriter(OutputStream): " + pout.toString().trim());

        InputStream none = InputStream.nullInputStream();
        System.out.println("nullInputStream: " + none.read() + " " + none.read(new byte[4], 0, 4));

        try { throw new UncheckedIOException("wrapped", new IOException("inner")); }
        catch (UncheckedIOException e) { System.out.println("UncheckedIOException: " + e.getMessage() + " / " + e.getCause().getMessage()); }
    }
}
