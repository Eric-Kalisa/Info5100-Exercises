import java.io.FileInputStream;
import java.io.ObjectInputStream;
import java.io.IOException;

public class LoadsShape {

    public static void main(String[] args) {

        try {
            ObjectInputStream ois = new ObjectInputStream(
                    new FileInputStream("shapes.ser")
            );

            Shape[] shapes = (Shape[]) ois.readObject();
            ois.close();

            System.out.println("Shapes deserialized:\n");

            for (Shape s : shapes) {
                System.out.println("ID: " + s.getId());
                System.out.println("Area: " + s.calculateArea());
                System.out.println("Perimeter: " + s.calculatePerimeter());
                System.out.println("Color: " + Shape.getColor()); // ⚠️ may be null
                System.out.println("-------------------");
            }

        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
        }
    }
}