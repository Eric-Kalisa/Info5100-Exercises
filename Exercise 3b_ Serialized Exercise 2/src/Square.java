public class Square extends Rectangle {

    public Square(String id, double side) {
        super(id,side, side);
        System.out.println("Square created with ID: " + id);
    }

    public void setSide(double side) {
        this.length = side;
        this.width = side;
    }

    public double getSide() {
        return length;
    }
}