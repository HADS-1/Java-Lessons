/*Regulator Compliance Reporter
Generate regulatory reports that must:
Aggregate transaction data across multiple accounts
Flag transactions over $10,000 (CTR - Currency Transaction Report)
Detect structuring patterns (multiple just-under-$10k transactions)
Generate SAR (Suspicious Activity Report) narratives automatically
Format output to specific government requirements*/

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class InterbankRoutingOptimizer {

    private Map<String, Bank> banks;
    private List<CorrespondentRoute> routes;
    private Map<String, Map<String, CorrespondentAgreement>> correspondentNetwork;

    public InterbankRoutingOptimizer() {
        this.banks = new HashMap<>();
        this.routes = new ArrayList<>();
        this.correspondentNetwork = new HashMap<>();
        initializeBanks();
        initializeCorrespondentNetwork();
    }

    private void initializeBanks() {
        banks.put("CHASE", new Bank("CHASE", "JPMorgan Chase", "US/Eastern",
                LocalTime.of(18, 0), LocalTime.of(22, 0)));
        banks.put("BOA", new Bank("BOA", "Bank of America", "US/Eastern",
                LocalTime.of(17, 30), LocalTime.of(21, 30)));
        banks.put("CITI", new Bank("CITI", "Citibank", "US/Eastern",
                LocalTime.of(18, 0), LocalTime.of(22, 0)));
        banks.put("WELLS", new Bank("WELLS", "Wells Fargo", "US/Pacific",
                LocalTime.of(17, 0), LocalTime.of(20, 0)));
        banks.put("HSBC", new Bank("HSBC", "HSBC", "Europe/London",
                LocalTime.of(17, 0), LocalTime.of(23, 0)));
        banks.put("DB", new Bank("DB", "Deutsche Bank", "Europe/Berlin",
                LocalTime.of(16, 0), LocalTime.of(22, 0)));
        banks.put("BARCLAYS", new Bank("BARCLAYS", "Barclays", "Europe/London",
                LocalTime.of(17, 0), LocalTime.of(23, 0)));
        banks.put("MIZUHO", new Bank("MIZUHO", "Mizuho Bank", "Asia/Tokyo",
                LocalTime.of(15, 0), LocalTime.of(19, 0)));
    }

    private void initializeCorrespondentNetwork() {
        // Initialize correspondent relationships with costs in basis points (bps)
        addCorrespondentRoute("CHASE", "BOA", 0.5, 4, "USD", 1);
        addCorrespondentRoute("CHASE", "CITI", 0.3, 2, "USD", 1);
        addCorrespondentRoute("CHASE", "HSBC", 0.8, 24, "USD", 2);
        addCorrespondentRoute("BOA", "WELLS", 0.4, 6, "USD", 1);
        addCorrespondentRoute("BOA", "BARCLAYS", 0.7, 48, "USD", 2);
        addCorrespondentRoute("CITI", "DB", 0.6, 24, "USD", 2);
        addCorrespondentRoute("CITI", "MIZUHO", 0.9, 48, "USD", 2);
        addCorrespondentRoute("WELLS", "CHASE", 0.5, 4, "USD", 1);
        addCorrespondentRoute("HSBC", "BARCLAYS", 0.3, 2, "USD", 1);
        addCorrespondentRoute("HSBC", "DB", 0.4, 4, "USD", 1);
        addCorrespondentRoute("DB", "MIZUHO", 0.7, 24, "USD", 2);
        addCorrespondentRoute("BARCLAYS", "CHASE", 0.6, 4, "USD", 1);
        addCorrespondentRoute("MIZUHO", "CITI", 0.8, 24, "USD", 2);

        // Additional routes for redundancy
        addCorrespondentRoute("CHASE", "BARCLAYS", 1.0, 72, "USD", 3);
        addCorrespondentRoute("BOA", "HSBC", 0.9, 48, "USD", 2);
        addCorrespondentRoute("CITI", "WELLS", 0.7, 8, "USD", 2);
    }

    private void addCorrespondentRoute(String fromBank, String toBank, double costBps,
                                       int settlementHours, String currency, int hops) {
        CorrespondentAgreement agreement = new CorrespondentAgreement(
                fromBank, toBank, costBps, settlementHours, currency, hops);

        correspondentNetwork.computeIfAbsent(fromBank, k -> new HashMap<>())
                .put(toBank, agreement);

        // Add route to list for graph algorithms
        routes.add(new CorrespondentRoute(fromBank, toBank, costBps, settlementHours, currency));
    }

    public RoutingResult findOptimalRoute(TransferRequest request) {
        RoutingResult result = new RoutingResult();
        result.requestId = UUID.randomUUID().toString();
        result.fromBank = request.fromBank;
        result.toBank = request.toBank;
        result.amount = request.amount;

        // Find all possible paths using BFS/DFS
        List<List<String>> allPaths = findAllPaths(request.fromBank, request.toBank);

        if (allPaths.isEmpty()) {
            result.success = false;
            result.message = "No route found between banks";
            return result;
        }

        // Evaluate each path
        List<RoutingOption> options = new ArrayList<>();
        for (List<String> path : allPaths) {
            RoutingOption option = evaluatePath(path, request);
            if (option.feasible) {
                options.add(option);
            }
        }

        if (options.isEmpty()) {
            result.success = false;
            result.message = "No feasible routes based on cut-off times";
            return result;
        }

        // Sort options by cost and time
        options.sort(Comparator.comparingDouble((RoutingOption o) -> o.totalCostBps)
                .thenComparingInt(o -> o.totalSettlementHours));

        RoutingOption bestOption = options.get(0);
        result.selectedRoute = bestOption.route;
        result.totalCost = bestOption.totalCost;
        result.totalCostBps = bestOption.totalCostBps;
        result.settlementTime = bestOption.totalSettlementHours;
        result.estimatedCompletionTime = calculateCompletionTime(bestOption);
        result.fallbackOptions = options.size() > 1 ? options.subList(1, Math.min(4, options.size())) : new ArrayList<>();
        result.success = true;
        result.message = "Optimal route found";

        return result;
    }

    private List<List<String>> findAllPaths(String start, String end) {
        List<List<String>> allPaths = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        List<String> currentPath = new ArrayList<>();
        currentPath.add(start);
        dfsFindPaths(start, end, visited, currentPath, allPaths);
        return allPaths;
    }

    private void dfsFindPaths(String current, String end, Set<String> visited,
                              List<String> currentPath, List<List<String>> allPaths) {
        if (current.equals(end)) {
            allPaths.add(new ArrayList<>(currentPath));
            return;
        }

        visited.add(current);
        Map<String, CorrespondentAgreement> neighbors = correspondentNetwork.get(current);

        if (neighbors != null) {
            for (String neighbor : neighbors.keySet()) {
                if (!visited.contains(neighbor) && currentPath.size() < 5) { // Limit path length
                    currentPath.add(neighbor);
                    dfsFindPaths(neighbor, end, visited, currentPath, allPaths);
                    currentPath.remove(currentPath.size() - 1);
                }
            }
        }

        visited.remove(current);
    }

    private RoutingOption evaluatePath(List<String> path, TransferRequest request) {
        RoutingOption option = new RoutingOption();
        option.route = path;
        option.totalCostBps = 0;
        option.totalSettlementHours = 0;
        option.feasible = true;

        // Calculate cumulative cost and time
        for (int i = 0; i < path.size() - 1; i++) {
            String fromBank = path.get(i);
            String toBank = path.get(i + 1);

            CorrespondentAgreement agreement = correspondentNetwork.get(fromBank).get(toBank);
            if (agreement == null) {
                option.feasible = false;
                break;
            }

            option.totalCostBps += agreement.costBps;
            option.totalSettlementHours += agreement.settlementHours;

            // Check cut-off times
            Bank bank = banks.get(fromBank);
            if (!isWithinCutoff(bank, request.initiationTime, agreement.settlementHours)) {
                option.feasible = false;
                break;
            }
        }

        if (option.feasible) {
            option.totalCost = request.amount * (option.totalCostBps / 10000.0);
        }

        return option;
    }

    private boolean isWithinCutoff(Bank bank, LocalDateTime initiationTime, int processingHours) {
        LocalDateTime settlementTime = initiationTime.plusHours(processingHours);

        // Check if settlement time exceeds bank's cut-off
        LocalTime cutOffTime = bank.cutOffTime;
        LocalTime settlementLocalTime = settlementTime.toLocalTime();

        // If settlement time is after cut-off, it will process next day
        return settlementLocalTime.isBefore(cutOffTime) ||
                settlementLocalTime.equals(cutOffTime);
    }

    private LocalDateTime calculateCompletionTime(RoutingOption option) {
        LocalDateTime completionTime = LocalDateTime.now();
        for (int i = 0; i < option.route.size() - 1; i++) {
            String fromBank = option.route.get(i);
            CorrespondentAgreement agreement = correspondentNetwork.get(fromBank)
                    .get(option.route.get(i + 1));
            completionTime = completionTime.plusHours(agreement.settlementHours);

            // Adjust for weekend/holiday (simplified)
            if (completionTime.getDayOfWeek().getValue() > 5) {
                completionTime = completionTime.plusDays(1);
            }
        }
        return completionTime;
    }

    public void handleFailedRouting(TransferRequest request, RoutingResult originalResult) {
        System.out.println("\n=== HANDLING ROUTING FAILURE ===");
        System.out.println("Original routing failed. Activating fallback...");

        if (originalResult.fallbackOptions != null && !originalResult.fallbackOptions.isEmpty()) {
            RoutingOption fallback = originalResult.fallbackOptions.get(0);
            System.out.println("Using fallback route: " + fallback.route);
            System.out.println("Fallback cost: $" + String.format("%.2f", fallback.totalCost));
            System.out.println("Fallback settlement time: " + fallback.totalSettlementHours + " hours");

            // Retry with fallback
            TransferRequest retryRequest = new TransferRequest(
                    request.fromBank, request.toBank, request.amount, request.initiationTime);
            RoutingResult retryResult = findOptimalRoute(retryRequest);

            if (retryResult.success) {
                System.out.println("✓ Fallback routing successful!");
                System.out.println("New route: " + retryResult.selectedRoute);
                System.out.println("New estimated completion: " + retryResult.estimatedCompletionTime);
            } else {
                System.out.println("✗ All fallback routes failed. Manual intervention required.");
            }
        } else {
            System.out.println("No fallback routes available. Manual processing required.");
        }
    }

    public void trackSettlementTimes() {
        System.out.println("\n=== SETTLEMENT TIME TRACKING ===");
        System.out.printf("%-20s %-20s %-15s %-20s%n", "From Bank", "To Bank", "Settlement Hours", "Average Time");
        System.out.println("=".repeat(75));

        Map<String, Map<String, List<Integer>>> settlementHistory = new HashMap<>();

        // Simulate settlement history
        Random random = new Random();
        for (CorrespondentRoute route : routes) {
            settlementHistory.computeIfAbsent(route.fromBank, k -> new HashMap<>())
                    .computeIfAbsent(route.toBank, k -> new ArrayList<>())
                    .add(route.settlementHours);

            // Add some variance to actual settlement times
            for (int i = 0; i < 10; i++) {
                int variance = random.nextInt(4) - 2; // -2 to +2 hours
                int actualTime = Math.max(1, route.settlementHours + variance);
                settlementHistory.get(route.fromBank).get(route.toBank).add(actualTime);
            }
        }

        // Display settlement performance
        for (CorrespondentRoute route : routes) {
            List<Integer> times = settlementHistory.get(route.fromBank).get(route.toBank);
            double average = times.stream().mapToInt(Integer::intValue).average().orElse(0);
            System.out.printf("%-20s %-20s %-15d %-20.1f%n",
                    route.fromBank, route.toBank, route.settlementHours, average);

            if (average > route.settlementHours * 1.2) {
                System.out.printf("  ⚠️  Warning: Slower than expected (%.1f hrs vs %d hrs)%n",
                        average, route.settlementHours);
            }
        }
    }

    public void generateRoutingReport() {
        System.out.println("\n=== INTERBANK ROUTING OPTIMIZATION REPORT ===");
        System.out.println("=".repeat(80));

        // Network statistics
        System.out.println("\nNetwork Topology Statistics:");
        System.out.printf("Total Banks in Network: %d%n", banks.size());
        System.out.printf("Total Correspondent Routes: %d%n", routes.size());
        System.out.printf("Average Hops Between Banks: %.1f%n", calculateAveragePathLength());

        // Cost analysis
        System.out.println("\nCost Analysis (per $1,000,000):");
        double avgCostBps = routes.stream().mapToDouble(r -> r.costBps).average().orElse(0);
        System.out.printf("Average Cost: %.2f bps ($%.2f)%n", avgCostBps, avgCostBps * 100);

        // Time analysis
        System.out.println("\nSettlement Time Analysis:");
        double avgTime = routes.stream().mapToInt(r -> r.settlementHours).average().orElse(0);
        System.out.printf("Average Settlement Time: %.1f hours%n", avgTime);

        // Busiest correspondent banks
        System.out.println("\nBusiest Correspondent Banks:");
        Map<String, Long> hubScore = new HashMap<>();
        for (CorrespondentRoute route : routes) {
            hubScore.merge(route.fromBank, 1L, Long::sum);
            hubScore.merge(route.toBank, 1L, Long::sum);
        }

        hubScore.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(3)
                .forEach(entry -> {
                    Bank bank = banks.get(entry.getKey());
                    System.out.printf("%s (%s): %d connections%n",
                            entry.getKey(), bank.name, entry.getValue());
                });
    }

    private double calculateAveragePathLength() {
        List<String> bankList = new ArrayList<>(banks.keySet());
        int totalPaths = 0;
        int pathLengthSum = 0;

        for (int i = 0; i < bankList.size(); i++) {
            for (int j = i + 1; j < bankList.size(); j++) {
                List<List<String>> paths = findAllPaths(bankList.get(i), bankList.get(j));
                if (!paths.isEmpty()) {
                    int shortestPath = paths.stream()
                            .mapToInt(List::size)
                            .min()
                            .orElse(0);
                    pathLengthSum += shortestPath;
                    totalPaths++;
                }
            }
        }

        return totalPaths > 0 ? (double) pathLengthSum / totalPaths : 0;
    }
}

// Data classes
class Bank {
    String code;
    String name;
    String timeZone;
    LocalTime cutOffTime;
    LocalTime fedWireCutoff;

    Bank(String code, String name, String timeZone, LocalTime cutOffTime, LocalTime fedWireCutoff) {
        this.code = code;
        this.name = name;
        this.timeZone = timeZone;
        this.cutOffTime = cutOffTime;
        this.fedWireCutoff = fedWireCutoff;
    }
}

class CorrespondentAgreement {
    String fromBank;
    String toBank;
    double costBps; // basis points (1 bps = 0.01%)
    int settlementHours;
    String currency;
    int hops;

    CorrespondentAgreement(String fromBank, String toBank, double costBps,
                           int settlementHours, String currency, int hops) {
        this.fromBank = fromBank;
        this.toBank = toBank;
        this.costBps = costBps;
        this.settlementHours = settlementHours;
        this.currency = currency;
        this.hops = hops;
    }
}

class CorrespondentRoute {
    String fromBank;
    String toBank;
    double costBps;
    int settlementHours;
    String currency;

    CorrespondentRoute(String fromBank, String toBank, double costBps,
                       int settlementHours, String currency) {
        this.fromBank = fromBank;
        this.toBank = toBank;
        this.costBps = costBps;
        this.settlementHours = settlementHours;
        this.currency = currency;
    }
}

class TransferRequest {
    String fromBank;
    String toBank;
    double amount;
    LocalDateTime initiationTime;

    TransferRequest(String fromBank, String toBank, double amount, LocalDateTime initiationTime) {
        this.fromBank = fromBank;
        this.toBank = toBank;
        this.amount = amount;
        this.initiationTime = initiationTime;
    }
}

class RoutingOption {
    List<String> route;
    double totalCost;
    double totalCostBps;
    int totalSettlementHours;
    boolean feasible;
}

class RoutingResult {
    String requestId;
    String fromBank;
    String toBank;
    double amount;
    List<String> selectedRoute;
    double totalCost;
    double totalCostBps;
    int settlementTime;
    LocalDateTime estimatedCompletionTime;
    List<RoutingOption> fallbackOptions;
    boolean success;
    String message;
}

