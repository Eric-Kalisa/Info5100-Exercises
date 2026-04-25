public class Chair {
    String id, material, color, type, brand, roomLocation, shape;
    int legs;
    double price;

    public Chair(String id) {
        this.id = id;
        System.out.println("Chair created: " + id);
    }

    void getRoomLocation() {}
    void getColor() {}
    void getShape() {}
}
