public class Circle extends Shape {

    private double radius;

    public Circle(String id, double radius) {
        super(id);
        this.radius = radius;
        System.out.println("Circle created with ID: " + id);
    }

    @Override
    public double calculateArea() {
        return Math.PI * radius * radius;
    }

    @Override
    public double calculatePerimeter() {
        return 2 * Math.PI * radius;
    }

    public double calculateDiameter() {
        return 2 * radius;
    }
}