/* jvmrecomp classlib (MIT). */
package java.nio.charset;

public class MalformedInputException extends CharacterCodingException {
    private final int inputLength;
    public MalformedInputException(int inputLength) { super("Input length = " + inputLength); this.inputLength = inputLength; }
    public int getInputLength() { return inputLength; }
}
