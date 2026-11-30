/* uses classlib -- Sequences: the classlib's LinkedList and ListIterator,
 * List's sequenced methods, TreeMap/TreeSet navigation, Collections
 * helpers, Charset and its coders, and the runtime's newer String,
 * StringBuilder, Character and Class methods. */
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CoderResult;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Random;
import java.util.TreeMap;
import java.util.TreeSet;

public class Sequences {
    static class Base { }
    static class Derived extends Base { }

    public static void main(String[] args) throws Exception {
        LinkedList<String> ll = new LinkedList<>();
        ll.add("b"); ll.addFirst("a"); ll.addLast("c"); ll.add(1, "x"); ll.push("z");
        System.out.println("LinkedList: " + ll + " size " + ll.size() + " get(2) " + ll.get(2) + " first " + ll.getFirst() + " last " + ll.getLast());
        System.out.println("poll " + ll.poll() + " pop " + ll.pop() + " removeLast " + ll.removeLast() + " -> " + ll + " indexOf b " + ll.indexOf("b"));
        ListIterator<String> it = ll.listIterator();
        while (it.hasNext()) { String s = it.next(); if (s.equals("x")) { it.set("X"); it.add("y"); } }
        while (it.hasPrevious()) if (it.previous().equals("b")) it.remove();
        System.out.println("ListIterator: " + ll + " " + it.nextIndex());
        ll.removeIf(s -> s.equals("y"));
        System.out.println("removeIf: " + ll + " contains X " + ll.contains("X") + " peekLast " + ll.peekLast());
        StringBuilder rev = new StringBuilder();
        for (Iterator<String> d = new LinkedList<>(List.of("1", "2", "3")).descendingIterator(); d.hasNext(); ) rev.append(d.next());
        System.out.println("descending: " + rev);

        ArrayList<Integer> al = new ArrayList<>(List.of(5, 6, 7));
        al.addFirst(4);
        System.out.println("sequenced: " + al.getFirst() + " " + al.getLast() + " " + al.removeFirst() + " " + al.removeLast() + " " + al);
        ListIterator<Integer> ai = al.listIterator(al.size());
        StringBuilder back = new StringBuilder();
        while (ai.hasPrevious()) back.append(ai.previous());
        System.out.println("ArrayList backwards: " + back);

        TreeMap<String, Integer> tm = new TreeMap<>();
        for (String s : "pear apple fig kiwi banana cherry".split(" ")) tm.put(s, s.length());
        System.out.println("TreeMap: " + tm + " first " + tm.firstKey() + " last " + tm.lastEntry());
        System.out.println("floor(c) " + tm.floorKey("c") + " ceiling(c) " + tm.ceilingKey("c") + " lower(fig) " + tm.lowerKey("fig") + " higher(fig) " + tm.higherKey("fig") + " higher(pear) " + tm.higherKey("pear"));
        System.out.println("head(fig) " + tm.headMap("fig") + " tail(fig,false) " + tm.tailMap("fig", false) + " sub " + tm.subMap("b", "g"));
        System.out.println("descending " + tm.descendingMap().keySet() + " poll " + tm.pollFirstEntry() + " size " + tm.size());
        for (Map.Entry<String, Integer> e : tm.entrySet()) if (e.getKey().startsWith("k")) e.setValue(99);
        tm.keySet().remove("fig");
        System.out.println("after setValue/remove: " + tm + " get(kiwi) " + tm.get("kiwi") + " containsKey(fig) " + tm.containsKey("fig"));
        TreeMap<String, Integer> ci = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        ci.put("Beta", 1); ci.put("alpha", 2); ci.put("BETA", 3);
        System.out.println("case-insensitive: " + ci + " " + ci.get("ALPHA"));
        NavigableMap<Integer, String> rm = new TreeMap<>(Collections.reverseOrder());
        for (int i = 1; i <= 5; i++) rm.put(i, "v" + i);
        System.out.println("reverse order: " + rm.keySet() + " " + rm.firstEntry().getValue());

        TreeSet<Integer> ts = new TreeSet<>(List.of(9, 3, 7, 1, 5));
        System.out.println("TreeSet: " + ts + " first " + ts.first() + " last " + ts.last() + " floor(6) " + ts.floor(6) + " higher(9) " + ts.higher(9) + " head(5) " + ts.headSet(5) + " tail(5) " + ts.tailSet(5));
        System.out.println("pollFirst " + ts.pollFirst() + " pollLast " + ts.pollLast() + " add dup " + ts.add(5) + " -> " + ts + " descending " + ts.descendingSet());

        List<Integer> sh = new ArrayList<>();
        for (int i = 0; i < 10; i++) sh.add(i);
        Collections.shuffle(sh, new Random(42));
        System.out.println("shuffle(42): " + sh);
        Collections.sort(sh);
        System.out.println("binarySearch: " + Collections.binarySearch(sh, 7) + " " + Collections.binarySearch(sh, 42) + " min " + Collections.min(sh, Collections.reverseOrder()) + " singleton " + Collections.singletonList("one"));
        List<Integer> sync = Collections.synchronizedList(new ArrayList<>());
        sync.add(1); sync.add(2);
        System.out.println("synchronizedList: " + sync + " " + sync.size());
        System.out.println("SimpleEntry: " + new AbstractMap.SimpleEntry<>("k", 1) + " " + new AbstractMap.SimpleImmutableEntry<>("k", 1).equals(new AbstractMap.SimpleEntry<>("k", 1)));

        Charset u8 = Charset.forName("utf8");
        System.out.println("Charset: " + u8 + " " + u8.name() + " " + (u8 == StandardCharsets.UTF_8) + " " + Charset.isSupported("latin1") + " " + Charset.isSupported("EBCDIC-XYZ") + " default " + Charset.defaultCharset());
        try { Charset.forName("no-such-charset"); } catch (IllegalArgumentException e) { System.out.println("forName: " + e.getClass().getSimpleName() + " " + e.getMessage()); }
        CharsetEncoder ascii = StandardCharsets.US_ASCII.newEncoder();
        System.out.println("canEncode: " + ascii.canEncode("plain") + " " + ascii.canEncode("café") + " " + StandardCharsets.UTF_8.newEncoder().canEncode("𝄞") + " " + StandardCharsets.UTF_8.newEncoder().canEncode("\uD834"));
        ByteBuffer bb = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap("hé€𝄞"));
        StringBuilder hex = new StringBuilder();
        while (bb.hasRemaining()) hex.append(Integer.toHexString(bb.get() & 0xff)).append(' ');
        System.out.println("encode: " + hex.toString().trim());
        try { ascii.encode(CharBuffer.wrap("abé")); } catch (CharacterCodingException e) { System.out.println("ascii encode: " + e.getClass().getSimpleName() + " " + e.getMessage()); }
        ascii.onUnmappableCharacter(CodingErrorAction.REPLACE);
        ByteBuffer rep = ascii.encode(CharBuffer.wrap("abéc"));
        System.out.println("replaced: " + new String(rep.array(), 0, rep.limit(), StandardCharsets.US_ASCII));
        byte[] utf = { 'o', 'k', (byte) 0xc3, (byte) 0xa9, (byte) 0xe2, (byte) 0x82, (byte) 0xac, (byte) 0xf0, (byte) 0x9d, (byte) 0x84, (byte) 0x9e };
        CharBuffer cb = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(utf));
        System.out.println("decode: " + cb.toString().length() + " " + (int) cb.get(2) + " " + (int) cb.get(3) + " " + (int) cb.get(4) + " " + (int) cb.get(5));
        CharsetDecoder strict = StandardCharsets.UTF_8.newDecoder();
        try { strict.decode(ByteBuffer.wrap(new byte[] { 'a', (byte) 0xc3, 'b' })); } catch (CharacterCodingException e) { System.out.println("malformed: " + e.getMessage()); }
        CharBuffer lenient = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPLACE).decode(ByteBuffer.wrap(new byte[] { 'a', (byte) 0xff, 'b', (byte) 0xe2, (byte) 0x82 }));
        System.out.println("lenient: " + lenient.length() + " " + (int) lenient.get(1) + " " + lenient.get(2));
        CharBuffer small = CharBuffer.allocate(2);
        CoderResult cr = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap("abcd".getBytes()), small, true);
        System.out.println("CoderResult: " + cr + " overflow " + cr.isOverflow() + " " + CoderResult.malformedForLength(2) + " " + CoderResult.UNDERFLOW.isUnderflow());
        System.out.println("latin1 decode: " + (int) StandardCharsets.ISO_8859_1.newDecoder().decode(ByteBuffer.wrap(new byte[] { (byte) 0xe9 })).get(0));

        String s = "Hello World";
        System.out.println("regionMatches: " + s.regionMatches(true, 6, "WORLDS", 0, 5) + " " + s.regionMatches(6, "WORLD", 0, 5) + " contentEquals " + s.contentEquals(new StringBuilder("Hello World")) + " stripLeading [" + "  \t x ".stripLeading() + "]");
        char[] dst = new char[8];
        java.util.Arrays.fill(dst, '.');
        s.getChars(6, 11, dst, 1);
        System.out.println("getChars: " + new String(dst));
        StringBuilder sb = new StringBuilder("one two one");
        sb.append(new char[] { 'x', 'y', 'z' }, 1, 2).replace(4, 7, "2").ensureCapacity(100);
        System.out.println("StringBuilder: " + sb + " lastIndexOf " + sb.lastIndexOf("one") + " " + sb.lastIndexOf("one", 5) + " indexOf " + sb.indexOf("one", 1));
        System.out.println("Character: " + Character.isSurrogate('\uD834') + " " + (int) Character.highSurrogate(0x1D11E) + " " + (int) Character.lowSurrogate(0x1D11E) + " " + Character.charCount(0x1D11E) + " " + Character.compare('a', 'b') + " " + Byte.toUnsignedInt((byte) -1) + " " + Byte.parseByte("-12"));
        Object o = new Derived();
        Base b = Base.class.cast(o);
        System.out.println("Class.cast: " + (b == o) + " " + Base.class.cast(null) + " asSubclass " + Derived.class.asSubclass(Base.class).getSimpleName());
        try { String.class.cast(o); } catch (ClassCastException e) { System.out.println("cast: ClassCastException"); }
        System.out.println("names: " + Derived.class.getCanonicalName() + " " + Derived.class.getTypeName() + " enclosing " + Derived.class.getEnclosingClass().getName() + " anonymous " + new Object() { }.getClass().isAnonymousClass() + " " + Derived.class.isAnonymousClass());
        System.out.println("Enum.valueOf: " + java.util.concurrent.TimeUnit.valueOf("HOURS").ordinal() + " " + Enum.valueOf(java.util.concurrent.TimeUnit.class, "SECONDS").toMillis(2));
        try { java.util.concurrent.TimeUnit.valueOf("FORTNIGHTS"); } catch (IllegalArgumentException e) { System.out.println("valueOf: " + e.getMessage()); }
        List<String> words = new ArrayList<>(java.util.Arrays.asList("ccc", "a", "bb", "dd", "e", null));
        words.sort(java.util.Comparator.nullsFirst(java.util.Comparator.comparingInt(String::length).thenComparing(java.util.Comparator.reverseOrder())));
        System.out.println("Comparator: " + words);
        words.remove(null);
        words.sort(java.util.Comparator.<String, String>comparing(w -> w.substring(0, 1)).reversed());
        System.out.println("comparing().reversed(): " + words + " " + java.util.Comparator.<Integer>naturalOrder().compare(1, 2));
        System.out.println(String.format("format: [%5d][%-4s][%07.2f][%,d][%.3s][%3x][%-6b]", 42, "ab", -3.14159, 1234567, "abcdef", 255, true));
    }
}
