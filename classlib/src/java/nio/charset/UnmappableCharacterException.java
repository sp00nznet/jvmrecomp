/* jvmrecomp classlib (MIT). */
package java.nio.charset;

public class UnmappableCharacterException extends CharacterCodingException {
    private final int inputLength;
    public UnmappableCharacterException(int inputLength) { super("Input length = " + inputLength); this.inputLength = inputLength; }
    public int getInputLength() { return inputLength; }
}
