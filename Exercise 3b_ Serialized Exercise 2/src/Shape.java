import java.io.Serializable;

public abstract class Shape implements Serializable {

    private static final long serialVersionUID = 1L;

    protected static String color;   // ⚠️ static (not serialized)
    protected String id;

    public Shape(String id) {
        this.id = id;
    }

    public static void setColor(String newColor) {
        color = newColor;
    }

    public static String getColor() {
        return color;
    }

    public String getId() {
        return id;
    }

    public abstract double calculateArea();
    public abstract double calculatePerimeter();
}