// GcStress: allocate far more than the heap keeps, with some objects
// surviving across collections, and check every survivor is intact.
public class GcStress {
    static final class Node {
        final int id;
        final String tag;
        Node next;
        final int[] payload;
        Node(int id) { this.id = id; this.tag = "n" + id; this.payload = new int[] { id, id * 2, id * 3 }; }
    }

    public static void main(String[] args) {
        Node keep = null;
        long garbage = 0;
        for (int i = 0; i < 3_000_000; i++) {
            Node n = new Node(i);
            garbage += n.payload[2];
            if (i % 1000 == 0) { n.next = keep; keep = n; }
        }
        int count = 0;
        long check = 0;
        for (Node n = keep; n != null; n = n.next) {
            if (n.payload[1] != n.id * 2 || !n.tag.equals("n" + n.id)) { System.out.println("corrupt " + n.id); return; }
            count++;
            check += n.id;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 200_000; i++) { sb.append(i % 10); if (sb.length() > 1000) sb.setLength(0); }
        System.out.println("kept " + count + " check " + check + " garbage " + garbage + " sb " + sb.length());
    }
}
