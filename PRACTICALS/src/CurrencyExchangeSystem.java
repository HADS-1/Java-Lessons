/* Multi-Currency Exchange with Dynamic Fees
Build a currency exchange system that:
Supports 10+ currencies with live rates (simulated via API-like methods)
Implements dynamic fees based on: amount, time of day, user tier
Calculates hidden spreads between buy/sell rates
Tracks exchange rate history in arrays to detect volatility
Enforces regulatory limits per transaction and per day*/

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

// Main Exchange System
public class CurrencyExchangeSystem {
    private Map<String, Currency> currencies;
    private Map<String, User> users;
    private List<ExchangeRateSnapshot> rateHistory;
    private RegulatoryLimits regulatoryLimits;

    public CurrencyExchangeSystem() {
        this.currencies = new HashMap<>();
        this.users = new HashMap<>();
        this.rateHistory = new ArrayList<>();
        this.regulatoryLimits = new RegulatoryLimits();
        initializeCurrencies();
        startRateSimulation();
    }

    private void initializeCurrencies() {
        // Adding 10+ currencies with simulated rates (base USD)
        currencies.put("USD", new Currency("USD", "US Dollar", 1.0, 0.9995, 1.0005));
        currencies.put("EUR", new Currency("EUR", "Euro", 0.85, 0.849, 0.851));
        currencies.put("GBP", new Currency("GBP", "British Pound", 0.73, 0.729, 0.731));
        currencies.put("JPY", new Currency("JPY", "Japanese Yen", 110.5, 110.3, 110.7));
        currencies.put("CAD", new Currency("CAD", "Canadian Dollar", 1.25, 1.248, 1.252));
        currencies.put("AUD", new Currency("AUD", "Australian Dollar", 1.35, 1.348, 1.352));
        currencies.put("CHF", new Currency("CHF", "Swiss Franc", 0.92, 0.919, 0.921));
        currencies.put("CNY", new Currency("CNY", "Chinese Yuan", 6.45, 6.44, 6.46));
        currencies.put("INR", new Currency("INR", "Indian Rupee", 74.5, 74.4, 74.6));
        currencies.put("SGD", new Currency("SGD", "Singapore Dollar", 1.35, 1.348, 1.352));
        currencies.put("MXN", new Currency("MXN", "Mexican Peso", 20.1, 20.08, 20.12));
    }

    private void startRateSimulation() {
        // Simulate live rate updates every few seconds
        Timer timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                simulateRateFluctuation();
                recordRateHistory();
            }
        }, 0, 5000); // Update every 5 seconds
    }

    private void simulateRateFluctuation() {
        for (Currency currency : currencies.values()) {
            double fluctuation = (ThreadLocalRandom.current().nextDouble(-0.005, 0.005));
            double newMidRate = currency.midRate * (1 + fluctuation);
            currency.updateRates(newMidRate);
        }
    }

    private void recordRateHistory() {
        Map<String, Double> currentRates = new HashMap<>();
        for (Currency currency : currencies.values()) {
            currentRates.put(currency.code, currency.midRate);
        }
        rateHistory.add(new ExchangeRateSnapshot(LocalDateTime.now(), currentRates));

        // Keep last 1000 records
        if (rateHistory.size() > 1000) {
            rateHistory.remove(0);
        }
    }

    public User registerUser(String userId, UserTier tier, double dailyLimit) {
        User user = new User(userId, tier, dailyLimit);
        users.put(userId, user);
        return user;
    }

    public ExchangeResult exchange(String userId, String fromCurrency, String toCurrency,
                                   double amount, TransactionType type) {
        try {
            // Validate inputs
            validateUser(userId);
            validateCurrencies(fromCurrency, toCurrency);
            validateAmount(amount);

            User user = users.get(userId);
            Currency fromCurr = currencies.get(fromCurrency);
            Currency toCurr = currencies.get(toCurrency);

            // Check regulatory limits
            regulatoryLimits.checkTransactionLimit(amount);
            regulatoryLimits.checkDailyLimit(user, amount);

            // Calculate exchange with spread
            double effectiveRate = getEffectiveRate(fromCurr, toCurr, type);
            double spread = calculateSpread(fromCurr, toCurr);

            // Calculate dynamic fee
            double fee = calculateDynamicFee(amount, user, fromCurrency);

            // Calculate final amount
            double grossAmount = amount * effectiveRate;
            double netAmount = grossAmount - fee;

            // Check volatility
            double volatility = calculateVolatility(fromCurrency, 10);
            if (volatility > 0.02) { // 2% volatility threshold
                System.out.println("Warning: High volatility detected! Spread increased.");
                netAmount *= 0.99; // Additional 1% reduction during high volatility
            }

            // Update user's daily transaction total
            user.addDailyTransaction(amount);

            ExchangeResult result = new ExchangeResult(
                    userId, fromCurrency, toCurrency, amount, netAmount,
                    effectiveRate, spread, fee, volatility, LocalDateTime.now()
            );

            return result;

        } catch (Exception e) {
            System.err.println("Exchange failed: " + e.getMessage());
            return null;
        }
    }

    private double getEffectiveRate(Currency from, Currency to, TransactionType type) {
        if (type == TransactionType.BUY) {
            return (to.midRate / from.buyRate) * (1 - 0.001); // 0.1% buffer
        } else {
            return (to.sellRate / from.midRate) * (1 - 0.001);
        }
    }

    private double calculateSpread(Currency from, Currency to) {
        double fromSpread = (from.sellRate - from.buyRate) / from.midRate * 100;
        double toSpread = (to.sellRate - to.buyRate) / to.midRate * 100;
        return (fromSpread + toSpread) / 2;
    }

    private double calculateDynamicFee(double amount, User user, String currency) {
        double feeRate = 0.005; // Base fee 0.5%

        // Amount-based fee
        if (amount > 10000) {
            feeRate *= 0.7; // 30% discount for large transactions
        } else if (amount < 100) {
            feeRate *= 1.5; // 50% penalty for small transactions
        }

        // Time-based fee
        LocalTime now = LocalTime.now();
        if (now.isAfter(LocalTime.of(9, 0)) && now.isBefore(LocalTime.of(17, 0))) {
            feeRate *= 0.9; // 10% discount during business hours
        } else if (now.isAfter(LocalTime.of(22, 0)) || now.isBefore(LocalTime.of(6, 0))) {
            feeRate *= 1.3; // 30% premium during off-hours
        }

        // User tier-based fee
        switch (user.tier) {
            case PREMIUM:
                feeRate *= 0.5;
                break;
            case GOLD:
                feeRate *= 0.7;
                break;
            case SILVER:
                feeRate *= 0.9;
                break;
            case STANDARD:
                feeRate *= 1.0;
                break;
        }

        // Add small currency-specific adjustment
        if (currency.equals("JPY") || currency.equals("INR")) {
            feeRate *= 1.05; // 5% premium for less liquid currencies
        }

        double fee = amount * feeRate;
        return Math.round(fee * 100.0) / 100.0;
    }

    private double calculateVolatility(String currencyCode, int lookbackPeriods) {
        if (rateHistory.size() < lookbackPeriods) {
            return 0;
        }

        List<Double> rates = new ArrayList<>();
        for (int i = rateHistory.size() - lookbackPeriods; i < rateHistory.size(); i++) {
            Double rate = rateHistory.get(i).rates.get(currencyCode);
            if (rate != null) {
                rates.add(rate);
            }
        }

        if (rates.size() < 2) return 0;

        // Calculate standard deviation
        double mean = rates.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double variance = rates.stream()
                .mapToDouble(r -> Math.pow(r - mean, 2))
                .average()
                .orElse(0);

        return Math.sqrt(variance) / mean;
    }

    private void validateUser(String userId) throws Exception {
        if (!users.containsKey(userId)) {
            throw new Exception("User not found");
        }
    }

    private void validateCurrencies(String from, String to) throws Exception {
        if (!currencies.containsKey(from) || !currencies.containsKey(to)) {
            throw new Exception("Invalid currency code");
        }
        if (from.equals(to)) {
            throw new Exception("Cannot exchange same currency");
        }
    }

    private void validateAmount(double amount) throws Exception {
        if (amount <= 0) {
            throw new Exception("Amount must be positive");
        }
        if (amount > 50000) {
            throw new Exception("Amount exceeds maximum transaction limit of 50000");
        }
    }

    public void displayExchangeRates() {
        System.out.println("\n=== Current Exchange Rates (Base: USD) ===");
        System.out.printf("%-6s %-20s %-10s %-10s %-10s%n",
                "Code", "Currency", "Mid Rate", "Buy Rate", "Sell Rate");
        System.out.println("------------------------------------------------");
        for (Currency curr : currencies.values()) {
            System.out.printf("%-6s %-20s %-10.4f %-10.4f %-10.4f%n",
                    curr.code, curr.name, curr.midRate, curr.buyRate, curr.sellRate);
        }
    }
}

// Currency class
class Currency {
    String code;
    String name;
    double midRate;
    double buyRate;   // Lower than midRate for buy transactions
    double sellRate;  // Higher than midRate for sell transactions

    public Currency(String code, String name, double midRate, double buyRate, double sellRate) {
        this.code = code;
        this.name = name;
        this.midRate = midRate;
        this.buyRate = buyRate;
        this.sellRate = sellRate;
    }

    public void updateRates(double newMidRate) {
        this.midRate = newMidRate;
        // Maintain spread percentage
        double spreadPercent = 0.001; // 0.1% spread
        this.buyRate = this.midRate * (1 - spreadPercent);
        this.sellRate = this.midRate * (1 + spreadPercent);
    }
}

// User class with tier system
class User {
    String userId;
    UserTier tier;
    double dailyLimit;
    double dailyTransactionTotal;
    List<Transaction> transactionHistory;

    public User(String userId, UserTier tier, double dailyLimit) {
        this.userId = userId;
        this.tier = tier;
        this.dailyLimit = dailyLimit;
        this.dailyTransactionTotal = 0;
        this.transactionHistory = new ArrayList<>();
    }

    public void addDailyTransaction(double amount) {
        dailyTransactionTotal += amount;
        transactionHistory.add(new Transaction(amount, LocalDateTime.now()));

        // Reset daily total at midnight (simplified)
        // In production, would check if last transaction was on a different day
    }

    public double getRemainingDailyLimit() {
        return dailyLimit - dailyTransactionTotal;
    }
}

// Exchange result class
class ExchangeResult {
    String userId;
    String fromCurrency;
    String toCurrency;
    double amount;
    double netAmount;
    double effectiveRate;
    double spread;
    double fee;
    double volatility;
    LocalDateTime timestamp;

    public ExchangeResult(String userId, String fromCurrency, String toCurrency,
                          double amount, double netAmount, double effectiveRate,
                          double spread, double fee, double volatility, LocalDateTime timestamp) {
        this.userId = userId;
        this.fromCurrency = fromCurrency;
        this.toCurrency = toCurrency;
        this.amount = amount;
        this.netAmount = netAmount;
        this.effectiveRate = effectiveRate;
        this.spread = spread;
        this.fee = fee;
        this.volatility = volatility;
        this.timestamp = timestamp;
    }

    public void display() {
        System.out.println("\n=== Exchange Result ===");
        System.out.printf("Transaction ID: %s%n", UUID.randomUUID().toString());
        System.out.printf("User: %s%n", userId);
        System.out.printf("Exchange: %.2f %s -> %.2f %s%n",
                amount, fromCurrency, netAmount, toCurrency);
        System.out.printf("Effective Rate: %.4f%n", effectiveRate);
        System.out.printf("Spread: %.2f%%%n", spread);
        System.out.printf("Fee: %.2f %s%n", fee, fromCurrency);
        System.out.printf("Volatility: %.2f%%%n", volatility * 100);
        System.out.printf("Time: %s%n", timestamp);
    }
}

// Regulatory limits class
class RegulatoryLimits {
    private static final double MAX_PER_TRANSACTION = 10000;
    private static final double MAX_PER_DAY = 25000;
    private static final double ANNUAL_LIMIT = 100000;
    private Map<String, Double> userDailyTotals;

    public RegulatoryLimits() {
        this.userDailyTotals = new HashMap<>();
    }

    public void checkTransactionLimit(double amount) throws Exception {
        if (amount > MAX_PER_TRANSACTION) {
            throw new Exception("Transaction exceeds regulatory limit of " + MAX_PER_TRANSACTION);
        }
    }

    public void checkDailyLimit(User user, double amount) throws Exception {
        if (user.getRemainingDailyLimit() < amount) {
            throw new Exception("Daily limit exceeded. Remaining: " + user.getRemainingDailyLimit());
        }
    }
}

// Exchange rate history snapshot
class ExchangeRateSnapshot {
    LocalDateTime timestamp;
    Map<String, Double> rates;

    public ExchangeRateSnapshot(LocalDateTime timestamp, Map<String, Double> rates) {
        this.timestamp = timestamp;
        this.rates = new HashMap<>(rates);
    }
}

// Transaction class
//class Transaction {
//    double amount;
//    LocalDateTime timestamp;
//
//    public Transaction(double amount, LocalDateTime timestamp) {
//        this.amount = amount;
//        this.timestamp = timestamp;
//    }
//}

// Enums
enum UserTier {
    STANDARD,
    SILVER,
    GOLD,
    PREMIUM
}

enum TransactionType {
    BUY,
    SELL
}

