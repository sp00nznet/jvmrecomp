/* jvmrecomp classlib -- our own java.awt.Rectangle (MIT): the integer
 * rectangle programs use as a plain value, headless. */
package java.awt;

public class Rectangle {
    public int x, y, width, height;

    public Rectangle() {}
    public Rectangle(int x, int y, int width, int height) { this.x = x; this.y = y; this.width = width; this.height = height; }
    public Rectangle(int width, int height) { this(0, 0, width, height); }
    public Rectangle(Rectangle r) { this(r.x, r.y, r.width, r.height); }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    public double getCenterX() { return x + width / 2.0; }
    public double getCenterY() { return y + height / 2.0; }
    public Rectangle getBounds() { return new Rectangle(this); }
    public void setBounds(int x, int y, int w, int h) { this.x = x; this.y = y; width = w; height = h; }
    public void setBounds(Rectangle r) { setBounds(r.x, r.y, r.width, r.height); }
    public void setLocation(int x, int y) { this.x = x; this.y = y; }
    public void setSize(int w, int h) { width = w; height = h; }
    public void setRect(double x, double y, double w, double h) {
        this.x = (int) Math.floor(x); this.y = (int) Math.floor(y);
        width = (int) Math.ceil(x + w) - this.x; height = (int) Math.ceil(y + h) - this.y;
    }
    public void translate(int dx, int dy) { x += dx; y += dy; }
    public void grow(int h, int v) { x -= h; y -= v; width += 2 * h; height += 2 * v; }
    public boolean isEmpty() { return width <= 0 || height <= 0; }
    public boolean contains(int px, int py) { return width > 0 && height > 0 && px >= x && py >= y && px < x + width && py < y + height; }
    public boolean contains(Rectangle r) { return contains(r.x, r.y) && r.x + r.width <= x + width && r.y + r.height <= y + height; }
    public boolean contains(double px, double py) { return width > 0 && height > 0 && px >= x && py >= y && px < x + width && py < y + height; }
    public boolean intersects(Rectangle r) {
        return !isEmpty() && !r.isEmpty() && r.x < x + width && r.y < y + height && x < r.x + r.width && y < r.y + r.height;
    }
    public Rectangle intersection(Rectangle r) {
        int x1 = Math.max(x, r.x), y1 = Math.max(y, r.y);
        int x2 = Math.min(x + width, r.x + r.width), y2 = Math.min(y + height, r.y + r.height);
        return new Rectangle(x1, y1, x2 - x1, y2 - y1);
    }
    public Rectangle union(Rectangle r) {
        int x1 = Math.min(x, r.x), y1 = Math.min(y, r.y);
        int x2 = Math.max(x + width, r.x + r.width), y2 = Math.max(y + height, r.y + r.height);
        return new Rectangle(x1, y1, x2 - x1, y2 - y1);
    }
    public void add(int px, int py) {
        int x1 = Math.min(x, px), y1 = Math.min(y, py);
        int x2 = Math.max(x + width, px), y2 = Math.max(y + height, py);
        setBounds(x1, y1, x2 - x1, y2 - y1);
    }
    public void add(Rectangle r) { setBounds(union(r)); }
    public boolean equals(Object o) {
        return o instanceof Rectangle r && r.x == x && r.y == y && r.width == width && r.height == height;
    }
    public int hashCode() { return ((x * 31 + y) * 31 + width) * 31 + height; }
    public String toString() { return "java.awt.Rectangle[x=" + x + ",y=" + y + ",width=" + width + ",height=" + height + "]"; }
}
