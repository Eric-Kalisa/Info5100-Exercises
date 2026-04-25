public class Car {
    String VIN; // unique ID of the car
    String brand;
    String model;
    String type; // SUV/sedan/truck
    int year;
    String color;
    double price;
    double mileage;
    boolean isElectric;

    public Car(String VIN) {
        this.VIN = VIN;
        System.out.println("car: " + VIN);
    }

    double getPrice() {
        return 0;
    }
    int getYear() { return 0;}

    // Nested Class 1
    static class Engine {
        String type;
        int horsepower;
        int cylinders;
        double capacity;
        String fuelType;
        boolean turbo;
        int rpm;
        double torque;

        Engine() {
            System.out.println("Engine created");
        }

        void ignite() {}
        void shutdown() {}
        void service() {}
    }

    // Nested Class 2
    static class Tire {
        String brand;
        int size;
        String type;
        double pressure;
        boolean tubeless;
        String material;
        int warrantyYears;
        String seasonType;

        Tire() {
            System.out.println("Tire created");
        }

        void inflate() {}
        void deflate() {}
        void rotate() {}
    }
}
