/* jvmrecomp classlib -- our own java.lang.StackTraceElement (MIT). */
package java.lang;

import java.util.Objects;

public final class StackTraceElement {
    private final String declaringClass, methodName, fileName;
    private final int lineNumber;

    public StackTraceElement(String declaringClass, String methodName, String fileName, int lineNumber) {
        this.declaringClass = Objects.requireNonNull(declaringClass);
        this.methodName = Objects.requireNonNull(methodName);
        this.fileName = fileName;
        this.lineNumber = lineNumber;
    }

    public String getClassName() { return declaringClass; }
    public String getMethodName() { return methodName; }
    public String getFileName() { return fileName; }
    public int getLineNumber() { return lineNumber; }
    public boolean isNativeMethod() { return lineNumber == -2; }

    public boolean equals(Object o) {
        return o instanceof StackTraceElement e && e.declaringClass.equals(declaringClass)
            && e.methodName.equals(methodName) && Objects.equals(e.fileName, fileName) && e.lineNumber == lineNumber;
    }

    public int hashCode() { return 31 * declaringClass.hashCode() + methodName.hashCode(); }

    public String toString() {
        String where = isNativeMethod() ? "Native Method"
            : fileName == null ? "Unknown Source"
            : lineNumber >= 0 ? fileName + ":" + lineNumber : fileName;
        return declaringClass + "." + methodName + "(" + where + ")";
    }
}
