/* jvmrecomp classlib -- our own java.io.FileReader (MIT): text from a FileInputStream. */
package java.io;

public class FileReader extends InputStreamReader {
    public FileReader(String name) throws FileNotFoundException { super(new FileInputStream(name)); }
    public FileReader(File f) throws FileNotFoundException { super(new FileInputStream(f)); }
    public FileReader(File f, java.nio.charset.Charset cs) throws IOException { super(new FileInputStream(f)); }
}
