public class Laptop {
    String id, brand, model, processor, os, color;
    int ram, storage;
    double price;

    public Laptop(String id) {
        this.id = id;
        System.out.println("Laptop created: " + id);
    }

    void getBrand() {}
    void getModel() {}
    void getColor() {}
}
