public class Rectangle extends Shape {

    protected double length;
    protected double width;

    public Rectangle(String id, double length, double width) {
        super(id);
        this.length = length;
        this.width = width;
        System.out.println("Rectangle created with ID: " + id);
    }

    @Override
    public double calculateArea() {
        return length * width;
    }

    @Override
    public double calculatePerimeter() {
        return 2 * (length + width);
    }

    public double calculateDiagonal() {
        return Math.sqrt(length * length + width * width);
    }

    public boolean isSquare() {
        return length == width;
    }
}
