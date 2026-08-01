// Main application class
public class CurrencyExchangeApp {
    public static void main(String[] args) {
        CurrencyExchangeSystem exchange = new CurrencyExchangeSystem();

        // Register users with different tiers
        exchange.registerUser("USER001", UserTier.STANDARD, 25000);
        exchange.registerUser("USER002", UserTier.GOLD, 50000);
        exchange.registerUser("USER003", UserTier.PREMIUM, 100000);

        // Display current rates
        exchange.displayExchangeRates();

        // Perform some exchanges
        System.out.println("\n=== Performing Exchanges ===");

        // Standard user, small amount
        ExchangeResult result1 = exchange.exchange("USER001", "USD", "EUR", 500, TransactionType.BUY);
        if (result1 != null) result1.display();

        // Gold user, large amount during business hours
        ExchangeResult result2 = exchange.exchange("USER002", "USD", "GBP", 15000, TransactionType.SELL);
        if (result2 != null) result2.display();

        // Premium user, exotic currency
        ExchangeResult result3 = exchange.exchange("USER003", "USD", "JPY", 3000, TransactionType.BUY);
        if (result3 != null) result3.display();

        // Wait for rate updates and show volatility
        try {
            System.out.println("\nWaiting for rate updates to calculate volatility...");
            Thread.sleep(6000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        exchange.displayExchangeRates();
    }
}
