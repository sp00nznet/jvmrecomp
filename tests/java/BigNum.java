/* uses classlib -- BigNum: the classlib's BigInteger and BigDecimal. */
import java.math.BigDecimal;
import java.math.BigInteger;

public class BigNum {
    public static void main(String[] args) {
        BigInteger two64 = BigInteger.ONE.shiftLeft(64);
        BigInteger max = new BigInteger("FFFFFFFFFFFFFFFF", 16);
        System.out.println(two64 + " " + max + " " + max.add(BigInteger.ONE).equals(two64) + " " + two64.bitLength());
        BigInteger id = BigInteger.valueOf(-76561198000000000L).add(two64);
        System.out.println(id + " " + id.longValue() + " " + id.signum() + " " + id.testBit(0) + " " + id.testBit(63));
        BigInteger big = new BigInteger("123456789012345678901234567890");
        System.out.println(big.multiply(big) + " " + big.negate().shiftRight(3) + " " + big.compareTo(two64));
        byte[] b = BigInteger.valueOf(-129).toByteArray();
        System.out.println(b.length + " " + b[0] + " " + b[1] + " " + new BigInteger(1, new byte[] { 1, 0 }) + " " + BigInteger.ZERO.setBit(70));
        BigDecimal d = new BigDecimal("12.50");
        System.out.println(d + " " + d.compareTo(new BigDecimal(12.5)) + " " + d.toBigInteger() + " " + BigDecimal.valueOf(7).compareTo(BigDecimal.ZERO) + " " + new BigDecimal(-3.75).toBigInteger());
    }
}
