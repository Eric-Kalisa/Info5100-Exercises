public class BankAccount {
    String id, accountHolder, accountType, branch, currency, status;
    double balance;
    String openDate;

    public BankAccount(String id) {
        this.id = id;
        System.out.println("BankAccount created: " + id);
    }

    void deposit() {}
    void withdraw() {}
    void transfer() {}
}
