import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BankStatementParser {

    private Map<String, Category> categories;
    private Map<String, Double> spendingByCategory;
    private Map<String, Map<Integer, Double>> spendingByDayOfWeek;
    private Map<String, Double> merchantSpending;
    private Map<String, List<Transaction>> subscriptions;
    private List<Transaction> allTransactions;

    public BankStatementParser() {
        initializeCategories();
        this.spendingByCategory = new HashMap<>();
        this.spendingByDayOfWeek = new HashMap<>();
        this.merchantSpending = new HashMap<>();
        this.subscriptions = new HashMap<>();
        this.allTransactions = new ArrayList<>();
    }

    private void initializeCategories() {
        categories = new HashMap<>();

        // 20+ spending categories with keywords
        categories.put("Groceries", new Category("Groceries",
                Arrays.asList("walmart", "kroger", "whole foods", "trader joe", "safeway", "aldi", "costco")));
        categories.put("Restaurants", new Category("Restaurants",
                Arrays.asList("mcdonald", "starbucks", "chipotle", "subway", "pizza hut", "kfc", "burger king")));
        categories.put("Transportation", new Category("Transportation",
                Arrays.asList("uber", "lyft", "taxi", "metro", "bus", "train", "gas", "shell", "exxon")));
        categories.put("Housing", new Category("Housing",
                Arrays.asList("rent", "mortgage", "property tax", "hoa", "repair", "maintenance")));
        categories.put("Utilities", new Category("Utilities",
                Arrays.asList("electric", "water", "gas bill", "internet", "cable", "phone bill", "sewer")));
        categories.put("Healthcare", new Category("Healthcare",
                Arrays.asList("cvs", "walgreens", "pharmacy", "doctor", "hospital", "dental", "vision", "medical")));
        categories.put("Insurance", new Category("Insurance",
                Arrays.asList("health insurance", "auto insurance", "life insurance", "home insurance", "geico", "progressive")));
        categories.put("Entertainment", new Category("Entertainment",
                Arrays.asList("netflix", "hulu", "spotify", "disney+", "hbo", "amazon prime", "movie", "cinema")));
        categories.put("Shopping", new Category("Shopping",
                Arrays.asList("amazon", "ebay", "target", "best buy", "walmart", "mall", "clothing")));
        categories.put("Education", new Category("Education",
                Arrays.asList("tuition", "bookstore", "coursera", "udemy", "school", "college", "university")));
        categories.put("Travel", new Category("Travel",
                Arrays.asList("flight", "hotel", "airbnb", "marriott", "hilton", "expedia", "booking")));
        categories.put("Subscriptions", new Category("Subscriptions",
                Arrays.asList("monthly", "recurring", "subscription", "membership")));
        categories.put("Bank Fees", new Category("Bank Fees",
                Arrays.asList("fee", "service charge", "overdraft", "atm fee")));
        categories.put("Investment", new Category("Investment",
                Arrays.asList("vanguard", "fidelity", "schwab", "robinhood", "stock", "etf", "mutual fund")));
        categories.put("Income", new Category("Income",
                Arrays.asList("salary", "deposit", "payroll", "direct deposit", "dividend")));
        categories.put("Transfer", new Category("Transfer",
                Arrays.asList("transfer", "zelle", "venmo", "paypal", "wire")));
        categories.put("Charity", new Category("Charity",
                Arrays.asList("donation", "charity", "nonprofit", "foundation", "church")));
        categories.put("Pet", new Category("Pet",
                Arrays.asList("pet store", "veterinary", "vet", "pet insurance", "grooming")));
        categories.put("Alcohol", new Category("Alcohol",
                Arrays.asList("liquor", "beer", "wine", "brewery", "distillery")));
        categories.put("Office", new Category("Office",
                Arrays.asList("staples", "office depot", "printer", "paper", "ink")));
    }

    public void parseStatement(String rawStatement) {
        String[] lines = rawStatement.split("\n");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy");

        for (String line : lines) {
            if (line.trim().isEmpty()) continue;

            // Parse different formats
            Transaction transaction = parseTransaction(line, formatter);
            if (transaction != null) {
                allTransactions.add(transaction);
                categorizeTransaction(transaction);
            }
        }

        detectSubscriptions();
        analyzePatterns();
    }

    private Transaction parseTransaction(String line, DateTimeFormatter formatter) {
        // Format 1: "01/15/2024,STARBUCKS #12345,$-5.75"
        // Format 2: "2024-01-15 - Amazon.com - $42.99"
        // Format 3: "01/15 WALMART 150.23"

        Transaction tx = null;

        // Format 1: Date,Description,Amount
        Pattern pattern1 = Pattern.compile("(\\d{2}/\\d{2}/\\d{4}),([^,]+),\\$?(-?\\d+\\.\\d{2})");
        Matcher m1 = pattern1.matcher(line);
        if (m1.find()) {
            tx = new Transaction();
            tx.date = LocalDate.parse(m1.group(1), formatter);
            tx.description = m1.group(2).trim();
            tx.amount = Math.abs(Double.parseDouble(m1.group(3)));
            tx.isDebit = Double.parseDouble(m1.group(3)) < 0;
            return tx;
        }

        // Format 2: Date - Description - Amount
        Pattern pattern2 = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})\\s*-\\s*([^-]+)\\s*-\\s*\\$?(\\d+\\.\\d{2})");
        Matcher m2 = pattern2.matcher(line);
        if (m2.find()) {
            tx = new Transaction();
            tx.date = LocalDate.parse(m2.group(1));
            tx.description = m2.group(2).trim();
            tx.amount = Double.parseDouble(m2.group(3));
            tx.isDebit = true; // Assume debit if has minus sign
            if (line.contains("-")) tx.isDebit = true;
            return tx;
        }

        // Format 3: MM/DD Description Amount
        Pattern pattern3 = Pattern.compile("(\\d{2}/\\d{2})\\s+([A-Za-z\\s]+)\\s+(\\d+\\.\\d{2})");
        Matcher m3 = pattern3.matcher(line);
        if (m3.find()) {
            tx = new Transaction();
            tx.date = LocalDate.parse(m3.group(1) + "/2024", formatter);
            tx.description = m3.group(2).trim();
            tx.amount = Double.parseDouble(m3.group(3));
            tx.isDebit = true;
            return tx;
        }

        return null;
    }

    private void categorizeTransaction(Transaction tx) {
        String description = tx.description.toLowerCase();
        String category = "Uncategorized";

        for (Map.Entry<String, Category> entry : categories.entrySet()) {
            for (String keyword : entry.getValue().keywords) {
                if (description.contains(keyword)) {
                    category = entry.getKey();
                    break;
                }
            }
        }

        tx.category = category;

        // Update spending by category
        if (tx.isDebit) {
            spendingByCategory.merge(category, tx.amount, Double::sum);

            // Update merchant spending
            String merchant = extractMerchant(description);
            merchantSpending.merge(merchant, tx.amount, Double::sum);

            // Update spending by day of week
            int dayOfWeek = tx.date.getDayOfWeek().getValue();
            spendingByDayOfWeek.computeIfAbsent(category, k -> new HashMap<>())
                    .merge(dayOfWeek, tx.amount, Double::sum);
        }
    }

    private String extractMerchant(String description) {
        // Extract merchant name from description
        String[] words = description.split("[\\s,]+");
        if (words.length > 0) {
            return words[0].toUpperCase();
        }
        return description;
    }

    private void detectSubscriptions() {
        Map<String, List<Transaction>> merchantTransactions = new HashMap<>();

        for (Transaction tx : allTransactions) {
            if (tx.isDebit) {
                String merchant = extractMerchant(tx.description);
                merchantTransactions.computeIfAbsent(merchant, k -> new ArrayList<>()).add(tx);
            }
        }

        // Detect recurring transactions (same amount, regular intervals)
        for (Map.Entry<String, List<Transaction>> entry : merchantTransactions.entrySet()) {
            List<Transaction> transactions = entry.getValue();
            if (transactions.size() >= 2) {
                // Check if amounts are similar and intervals are regular
                boolean isRecurring = true;
                double firstAmount = transactions.get(0).amount;
                for (int i = 1; i < transactions.size(); i++) {
                    if (Math.abs(transactions.get(i).amount - firstAmount) > 0.01) {
                        isRecurring = false;
                        break;
                    }
                }

                if (isRecurring && transactions.size() >= 2) {
                    // Calculate average interval in days
                    long totalDays = 0;
                    for (int i = 1; i < transactions.size(); i++) {
                        totalDays += java.time.temporal.ChronoUnit.DAYS.between(
                                transactions.get(i-1).date, transactions.get(i).date);
                    }
                    long avgInterval = totalDays / (transactions.size() - 1);

                    if (avgInterval <= 35) { // Monthly or more frequent
                        subscriptions.put(entry.getKey(), transactions);
                    }
                }
            }
        }
    }

    private void analyzePatterns() {
        System.out.println("\n=== SPENDING PATTERNS ANALYSIS ===\n");

        // Calculate historical averages
        Map<String, Double> monthlyAverages = new HashMap<>();
        Map<String, Double> weeklyAverages = new HashMap<>();

        for (Transaction tx : allTransactions) {
            if (tx.isDebit) {
                String monthKey = tx.date.getYear() + "-" + tx.date.getMonthValue();
                monthlyAverages.merge(tx.category, tx.amount, Double::sum);
                weeklyAverages.merge(tx.category, tx.amount, Double::sum);
            }
        }

        // Flag unusual spending
        System.out.println("UNUSUAL SPENDING DETECTION:");
        for (Transaction tx : allTransactions) {
            if (tx.isDebit) {
                double categoryAvg = monthlyAverages.getOrDefault(tx.category, 0.0) / 4.33; // Weekly average
                if (tx.amount > categoryAvg * 2) {
                    System.out.printf("⚠️  UNUSUAL: %s spent $%.2f at %s (2x above avg of $%.2f)%n",
                            tx.date, tx.amount, tx.description, categoryAvg);
                }
            }
        }

        // Display recurring subscriptions
        System.out.println("\n=== RECURRING SUBSCRIPTIONS DETECTED ===");
        for (Map.Entry<String, List<Transaction>> entry : subscriptions.entrySet()) {
            System.out.printf("📅 %s - $%.2f monthly%n", entry.getKey(), entry.getValue().get(0).amount);
        }

        // Display spending by category
        System.out.println("\n=== SPENDING BY CATEGORY ===");
        spendingByCategory.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(entry -> System.out.printf("%-20s $%,10.2f%n", entry.getKey(), entry.getValue()));

        // Display top merchants
        System.out.println("\n=== TOP 10 MERCHANTS ===");
        merchantSpending.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(10)
                .forEach(entry -> System.out.printf("%-30s $%,10.2f%n", entry.getKey(), entry.getValue()));
    }

    public void generateReport() {
        System.out.println("\n=== BANK STATEMENT ANALYSIS REPORT ===");
        System.out.printf("Total Transactions Processed: %d%n", allTransactions.size());

        double totalSpending = spendingByCategory.values().stream().mapToDouble(Double::doubleValue).sum();
        System.out.printf("Total Spending: $%,.2f%n", totalSpending);

        // Day of week patterns
        System.out.println("\nSPENDING BY DAY OF WEEK:");
        Map<Integer, Double> dailyTotal = new HashMap<>();
        for (Transaction tx : allTransactions) {
            if (tx.isDebit) {
                int dow = tx.date.getDayOfWeek().getValue();
                dailyTotal.merge(dow, tx.amount, Double::sum);
            }
        }

        String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        for (int i = 1; i <= 7; i++) {
            System.out.printf("%s: $%,.2f%n", days[i-1], dailyTotal.getOrDefault(i, 0.0));
        }
    }
}
