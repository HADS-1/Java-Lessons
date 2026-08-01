import java.time.LocalDateTime;

// Test the system
public class RoutingTest {
    public static void main(String[] args) {
        InterbankRoutingOptimizer optimizer = new InterbankRoutingOptimizer();

        // Test transfer request
        TransferRequest request = new TransferRequest(
                "CHASE", "MIZUHO", 1000000.00, LocalDateTime.now());

        System.out.println("\n=== INTERBANK TRANSFER ROUTING ===");
        System.out.println("From: CHASE (JPMorgan Chase)");
        System.out.println("To: MIZUHO (Mizuho Bank)");
        System.out.println("Amount: $" + String.format("%,.2f", request.amount));
        System.out.println("Initiation Time: " + request.initiationTime);

        // Find optimal route
        RoutingResult result = optimizer.findOptimalRoute(request);

        if (result.success) {
            System.out.println("\n✅ OPTIMAL ROUTE FOUND");
            System.out.println("Route: " + String.join(" -> ", result.selectedRoute));
            System.out.printf("Total Cost: $%,.2f (%.2f bps)%n", result.totalCost, result.totalCostBps);
            System.out.printf("Settlement Time: %d hours%n", result.settlementTime);
            System.out.printf("Estimated Completion: %s%n", result.estimatedCompletionTime);

            if (!result.fallbackOptions.isEmpty()) {
                System.out.println("\nFallback Options Available:");
                for (int i = 0; i < result.fallbackOptions.size(); i++) {
                    RoutingOption option = result.fallbackOptions.get(i);
                    System.out.printf("  %d. %s - Cost: $%.2f, Time: %d hrs%n",
                            i+1, String.join(" -> ", option.route),
                            option.totalCost, option.totalSettlementHours);
                }
            }
        } else {
            System.out.println("❌ " + result.message);
        }

        // Handle failure scenario
        TransferRequest failingRequest = new TransferRequest(
                "WELLS", "MIZUHO", 5000000.00, LocalDateTime.now().withHour(23));
        RoutingResult failingResult = optimizer.findOptimalRoute(failingRequest);

        if (!failingResult.success) {
            optimizer.handleFailedRouting(failingRequest, failingResult);
        }

        // Track settlement times
        optimizer.trackSettlementTimes();

        // Generate comprehensive report
        optimizer.generateRoutingReport();
    }
}
