import java.io.FileOutputStream;
import java.io.ObjectOutputStream;
import java.io.IOException;

public class SavesShape {

    public static void main(String[] args) {

        Shape.setColor("Red");

        Shape[] shapes = {
                new Circle("C1", 5),
                new Rectangle("R1", 4, 6),
                new Square("S1", 4),
                new Triangle("T1", 3, 4, 5)
        };

        try {
            ObjectOutputStream oos = new ObjectOutputStream(
                    new FileOutputStream("shapes.ser")
            );

            oos.writeObject(shapes);
            oos.close();

            System.out.println("Shapes serialized successfully.");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}