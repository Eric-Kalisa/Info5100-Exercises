public class Phone {
    String id, brand, model, os, color, carrier;
    int storage, batteryCapacity;
    double price;

    public Phone(String id) {
        this.id = id;
        System.out.println("Phone created: " + id);
    }

    void getBrand() {}
    void getModel() {}
    void getColor() {}
}
