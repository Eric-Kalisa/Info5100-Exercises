public abstract class Shape {

    static String color="none";

    protected String id;

    public Shape(String id) {
        this.id = id;
        System.out.println("Shape created with ID: " + id);
    }

    // Abstract methods (must be implemented by subclasses)
    public abstract double calculateArea();
    public abstract double calculatePerimeter();

    // Common methods

    public static void setColor(String newColor) {
        color = newColor;
    }
    public static String getColor() { return color; }
    public String getId() { return id;}



    public void displayInfo() {
        System.out.println("Shape ID: " + id + ", Color: " + color);
    }
}