public class Main {

  public static void main(String[] args) {

    // Set shared color for all shapes
    Shape.setColor("Red");

    // Create objects
    Shape circle1 = new Circle("C1", 5);
    Shape rectangle1 = new Rectangle("R1", 4, 6);
    Shape square1 = new Square("S1", 4);
    Shape triangle1 = new Triangle("T1", 3, 4, 5);

    System.out.println("\n--- Shape Information ---");

    // Test polymorphism
    Shape[] shapes = {circle1, rectangle1, square1, triangle1};

    for (Shape s : shapes) {
      s.displayInfo();

      System.out.println("Area: " + s.calculateArea());
      System.out.println("Perimeter: " + s.calculatePerimeter());

      System.out.println("---------------------------");
    }

    // Demonstrate static color behavior
    System.out.println("\nChanging color to Blue...");

    Shape.setColor("Blue");

    for (Shape s : shapes) {
        System.out.println("Shape ID: " + s.getId() +
                " | Color: " + Shape.getColor());
    }
  }
}