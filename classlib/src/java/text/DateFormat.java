/* jvmrecomp classlib -- our own java.text.DateFormat (MIT): the base of SimpleDateFormat. */
package java.text;

import java.util.Date;

public abstract class DateFormat {
    public abstract String format(Date date);
}
