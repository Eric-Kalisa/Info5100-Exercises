# E-Commerce System Design Patterns

```
┌─────────────────────────────────────────────────────────────────────────┐
│                          SINGLETON PATTERN                               │
│  ┌────────────────────────────────────────────────────────────────┐    │
│  │                     ConfigManager                               │    │
│  │  - static volatile instance                                     │    │
│  │  - taxRate: double                                              │    │
│  │  - appName: String                                              │    │
│  │  + getInstance(): ConfigManager                                 │    │
│  │  + getTaxRate(): double                                         │    │
│  │  + getAppName(): String                                         │    │
│  └────────────────────────────────────────────────────────────────┘    │
│  Purpose: Ensures single configuration instance across the app          │
└─────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────┐
│                          STRATEGY PATTERN                                │
│  ┌────────────────────────────────────────────────────────────────┐    │
│  │              <<interface>> PaymentStrategy                      │    │
│  │              + pay(amount: double): boolean                     │    │
│  └──────────────────────────┬──────────────────────────────────────┘    │
│                             │                                            │
│           ┌─────────────────┼─────────────────┐                         │
│           │                 │                 │                         │
│           ▼                 ▼                 ▼                         │
│  ┌─────────────────┐ ┌─────────────┐ ┌─────────────────┐              │
│  │ CreditCardPay   │ │ PayPalPay   │ │  CryptoPay      │              │
│  │ + pay()         │ │ + pay()     │ │  + pay()        │              │
│  └─────────────────┘ └─────────────┘ └─────────────────┘              │
│  Purpose: Runtime selection of payment method                           │
└─────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────┐
│                      OBSERVER PATTERN                                    │
│  ┌────────────────────────────────────────────────────────────────┐    │
│  │              <<interface>> Subscriber                           │    │
│  │              + update(event: String, order: Order): void        │    │
│  └──────────────────────────┬──────────────────────────────────────┘    │
│                             │                                            │
│           ┌─────────────────┼─────────────────┐                         │
│           │                 │                 │                         │
│           ▼                 ▼                 ▼                         │
│  ┌─────────────────┐ ┌─────────────┐ ┌─────────────────┐              │
│  │ EmailService    │ │ SMSService  │ │ AdminLogger     │              │
│  │ + update()      │ │ + update()  │ │ + update()      │              │
│  └─────────────────┘ └─────────────┘ └─────────────────┘              │
│                                                                           │
│  ┌────────────────────────────────────────────────────────────────┐    │
│  │                          Order (Subject)                        │    │
│  │  - subscribers: List<Subscriber>                                │    │
│  │  - paymentStrategy: PaymentStrategy                             │    │
│  │  + subscribe(s: Subscriber): void                               │    │
│  │  + unsubscribe(s: Subscriber): void                             │    │
│  │  - notifyAllSubscribers(event: String): void                    │    │
│  │  + checkout(): void                                             │    │
│  └────────────────────────────────────────────────────────────────┘    │
│  Purpose: Notifies multiple services when order events occur             │
└─────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────┐
│                        SYSTEM FLOW                                       │
│                                                                           │
│  main()                                                                   │
│    │                                                                      │
│    ├──> Create Order                                                     │
│    │      ├──> Add OrderItem(s)                                          │
│    │      ├──> Subscribe observers (Email, SMS, Logger)                  │
│    │      ├──> Set PaymentStrategy (CreditCard/PayPal/Crypto)            │
│    │      └──> checkout()                                                │
│    │            ├──> Get config from ConfigManager.getInstance()         │
│    │            ├──> Calculate total with tax                            │
│    │            ├──> Execute payment strategy                            │
│    │            └──> Notify all subscribers                              │
│                                                                           │
└─────────────────────────────────────────────────────────────────────────┘

## Design Pattern Summary

1. **Singleton Pattern** (ConfigManager)
   - Thread-safe double-checked locking
   - Centralized configuration management

2. **Strategy Pattern** (PaymentStrategy)
   - Encapsulates payment algorithms
   - Runtime selection of payment method
   - Easy to add new payment types

3. **Observer Pattern** (Subscriber/Order)
   - Loose coupling between Order and notification services
   - Multiple observers can react to order events
   - Easy to add/remove notification channels
