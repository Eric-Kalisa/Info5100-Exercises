import java.util.*;

public class EComm {
     static class ConfigManager {
        private static volatile ConfigManager instance;

        private double taxRate = 0.1;
        private String appName = "QuickShop Pro";

        private ConfigManager() {}

        public static ConfigManager getInstance() {
            if (instance == null) {
                synchronized (ConfigManager.class) {
                    if (instance == null) {
                        instance = new ConfigManager();
                    }
                }
            }
            return instance;
        }

        public double getTaxRate() { return taxRate; }
        public String getAppName() { return appName; }
    }
    interface PaymentStrategy {
        boolean pay(double amount);
    }
    class CreditCardPayment implements PaymentStrategy {
        public boolean pay(double amount) {
            System.out.println("[CreditCard] Processing $" + amount);
            return true; // simulate success
        }
    }

    class PayPalPayment implements PaymentStrategy {
        public boolean pay(double amount) {
            System.out.println("[PayPal] Processing $" + amount);
            return true;
        }
    }

    class CryptoPayment implements PaymentStrategy {
        public boolean pay(double amount) {
            System.out.println("[Crypto] Processing $" + amount);
            return true;
        }
    }


    interface Subscriber {
        void update(String event, Order order);
    }
    class EmailService implements Subscriber {
        public void update(String event, Order order) {
            System.out.println("[Email] " + event + " | Order ID: " + order.getId());
        }
    }

    class SMSService implements Subscriber {
        public void update(String event, Order order) {
            System.out.println("[SMS] " + event + " | Amount: $" + order.getTotal());
        }
    }

    class AdminLogger implements Subscriber {
        public void update(String event, Order order) {
            System.out.println("[LOG] " + event + " | Status: " + order.getStatus());
        }
    }
    class OrderItem {
        private String name;
        private double price;
        private int quantity;

        public OrderItem(String name, double price, int quantity) {
            this.name = name;
            this.price = price;
            this.quantity = quantity;
        }

        public double getTotal() {
            return price * quantity;
        }
    }
    enum OrderStatus {
        CREATED, PAID, FAILED
    }
    class Order {
        private static int counter = 1;

        private int id;
        private List<OrderItem> items = new ArrayList<>();
        private List<Subscriber> subscribers = new ArrayList<>();
        private PaymentStrategy paymentStrategy;
        private OrderStatus status;

        public Order() {
            this.id = counter++;
            this.status = OrderStatus.CREATED;
        }

        public int getId() { return id; }
        public OrderStatus getStatus() { return status; }

        public void addItem(OrderItem item) {
            items.add(item);
        }

        public double getSubtotal() {
            return items.stream().mapToDouble(OrderItem::getTotal).sum();
        }

        public double getTotal() {
            double subtotal = getSubtotal();
            double tax = subtotal * ConfigManager.getInstance().getTaxRate();
            return subtotal + tax;
        }

        public void setPaymentStrategy(PaymentStrategy strategy) {
            this.paymentStrategy = strategy;
        }

        public void subscribe(Subscriber s) {
            subscribers.add(s);
        }

        public void unsubscribe(Subscriber s) {
            subscribers.remove(s);
        }

        private void notifyAllSubscribers(String event) {
            for (Subscriber s : subscribers) {
                s.update(event, this);
            }
        }

        public void checkout() {
            System.out.println("=== " + ConfigManager.getInstance().getAppName() + " ===");
            System.out.println("Order ID: " + id);
            System.out.println("Subtotal: $" + getSubtotal());
            System.out.println("Total (with tax): $" + getTotal());

            if (paymentStrategy == null) {
                throw new IllegalStateException("Payment method not set");
            }

            boolean success = paymentStrategy.pay(getTotal());

            if (success) {
                status = OrderStatus.PAID;
                notifyAllSubscribers("Order Paid");
            } else {
                status = OrderStatus.FAILED;
                notifyAllSubscribers("Payment Failed");
            }
        }
    }
    public static void main(String[] args) {
        EComm ecomm = new EComm();
        Order order = ecomm.new Order();

        // Add items
        order.addItem(ecomm.new OrderItem("Laptop", 800, 1));
        order.addItem(ecomm.new OrderItem("Mouse", 20, 2));

        // Observers (event subscribers)
        order.subscribe(ecomm.new EmailService());
        order.subscribe(ecomm.new SMSService());
        order.subscribe(ecomm.new AdminLogger());

        // Strategy selection (runtime)
        order.setPaymentStrategy(ecomm.new PayPalPayment());

        // Checkout
        order.checkout();
    }
}
