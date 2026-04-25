public class Triangle extends Shape {

    private double sideA;
    private double sideB;
    private double sideC;

    public Triangle(String id,
                    double sideA, double sideB, double sideC) {
        super(id);
        this.sideA = sideA;
        this.sideB = sideB;
        this.sideC = sideC;
        System.out.println("Triangle created with ID: " + id);
    }

    @Override
    public double calculateArea() {
        double s = calculatePerimeter() / 2;
        return Math.sqrt(s * (s - sideA) * (s - sideB) * (s - sideC));
    }

    @Override
    public double calculatePerimeter() {
        return sideA + sideB + sideC;
    }

    public boolean isEquilateral() {
        return sideA == sideB && sideB == sideC;
    }
}
