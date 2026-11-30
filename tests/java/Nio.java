/* uses classlib -- Nio: the classlib's java.nio buffers (heap, direct,
 * byte order, typed views, slices, compact) and java.nio.file (Path
 * arithmetic, Files on a scratch directory under the working directory). */
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.CharBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.BufferUnderflowException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

public class Nio {
    public static void main(String[] args) throws Exception {
        ByteBuffer b = ByteBuffer.allocate(32);
        b.putInt(0x01020304).putShort((short) -2).putLong(1L << 40).putFloat(1.5f).putDouble(-0.25).put((byte) 7);
        System.out.println("pos " + b.position() + " rem " + b.remaining());
        b.flip();
        System.out.println(Integer.toHexString(b.getInt()) + " " + b.getShort() + " " + b.getLong() + " " + b.getFloat() + " " + b.getDouble() + " " + b.get());
        System.out.println("byte 0 " + b.get(0) + " order " + b.order());
        b.clear();
        b.order(ByteOrder.LITTLE_ENDIAN).putInt(0, 0x01020304);
        System.out.println("little: " + b.get(0) + " " + b.get(3) + " native " + ByteOrder.nativeOrder());
        try { ByteBuffer.allocate(2).getInt(); } catch (BufferUnderflowException e) { System.out.println("underflow"); }

        ByteBuffer d = ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder());
        FloatBuffer fv = d.asFloatBuffer();
        fv.put(2.5f).put(-1f);
        System.out.println("direct " + d.isDirect() + " view " + fv.position() + "/" + fv.capacity() + " bytes " + d.getFloat(0) + " " + d.getFloat(4));
        IntBuffer ib = IntBuffer.wrap(new int[] { 1, 2, 3, 4, 5 });
        ib.position(2);
        IntBuffer sl = ib.slice();
        sl.put(0, 30);
        System.out.println("slice " + sl.capacity() + " " + ib.get(2) + " " + ib.array()[2]);
        ByteBuffer c = ByteBuffer.wrap("abcdef".getBytes());
        c.get(); c.get();
        c.compact();
        System.out.println("compact pos " + c.position() + " first " + (char) c.get(0));
        byte[] out = new byte[3];
        ByteBuffer.wrap(new byte[] { 9, 8, 7, 6 }, 1, 3).get(out);
        System.out.println("wrap/get " + out[0] + out[1] + out[2]);
        CharBuffer cb = CharBuffer.wrap("hello");
        System.out.println("chars " + cb.length() + " " + cb.charAt(1) + " " + cb);

        Path p = Paths.get("a/b", "c.txt");
        System.out.println("path " + p + " name " + p.getFileName() + " parent " + p.getParent() + " abs " + p.isAbsolute());
        System.out.println("normalize " + Paths.get("a/./b/../c").normalize() + " resolve " + Paths.get("x").resolve("y/z")
                + " relativize " + Paths.get("a/b").relativize(Paths.get("a/c/d")));
        System.out.println("starts " + p.startsWith("a") + " ends " + p.endsWith("c.txt") + " count " + p.getNameCount());

        Path dir = Paths.get("nio-scratch");
        Files.createDirectories(dir.resolve("sub"));
        Path f = dir.resolve("sub/data.txt");
        Files.write(f, "line one\nline two\n".getBytes());
        List<String> lines = Files.readAllLines(f);
        System.out.println("files: exists " + Files.exists(f) + " size " + Files.size(f) + " lines " + lines.size() + " " + lines.get(1));
        Path g = dir.resolve("moved.txt");
        Files.move(f, g, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("moved: " + Files.exists(f) + " " + Files.exists(g) + " " + Files.readString(g).length());
        System.out.println("list: " + Files.list(dir).count());
        Files.delete(g);
        Files.delete(dir.resolve("sub"));
        Files.delete(dir);
        try { Files.delete(dir); } catch (NoSuchFileException e) { System.out.println("deleted: NoSuchFileException"); }

        java.util.List<String> words = java.util.Arrays.asList("pear", "fig", "apple", "kiwi", "fig");
        System.out.println("stream: " + words.stream().filter(w -> w.length() > 3).map(String::toUpperCase).sorted()
                .collect(java.util.stream.Collectors.joining(",")) + " distinct " + words.stream().distinct().count()
                + " any " + words.stream().anyMatch("kiwi"::equals) + " first " + words.stream().findFirst().get());
        System.out.println("ints: " + java.util.stream.IntStream.range(0, 10).filter(i -> i % 2 == 0).sum()
                + " mapToInt " + words.stream().mapToInt(String::length).sum()
                + " toList " + words.stream().skip(1).limit(2).toList());
    }
}
