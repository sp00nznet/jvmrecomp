/* uses classlib -- Digest: the classlib's MessageDigest (MD5, SHA-1, SHA-256) and HexFormat. */
import java.security.MessageDigest;
import java.util.HexFormat;

public class Digest {
    public static void main(String[] args) throws Exception {
        byte[] big = new byte[1000];
        for (int i = 0; i < big.length; i++) big[i] = (byte) (i * 7);
        for (String alg : new String[] { "MD5", "SHA-1", "SHA-256" }) {
            MessageDigest md = MessageDigest.getInstance(alg);
            System.out.println(alg + " abc " + HexFormat.of().formatHex(md.digest("abc".getBytes())));
            md.update(big, 0, 500);
            MessageDigest copy = (MessageDigest) md.clone();
            md.update(big, 500, 500);
            System.out.println(alg + " 1000 " + HexFormat.of().formatHex(md.digest()) + " len " + md.getDigestLength());
            System.out.println(alg + " half " + HexFormat.ofDelimiter(":").withUpperCase().formatHex(copy.digest(), 0, 4));
        }
    }
}
