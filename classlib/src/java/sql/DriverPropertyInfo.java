/* jvmrecomp classlib -- our own java.sql.DriverPropertyInfo (MIT). */
package java.sql;

public class DriverPropertyInfo {
    public String name, description, value;
    public boolean required;
    public String[] choices;
    public DriverPropertyInfo(String name, String value) { this.name = name; this.value = value; }
}
