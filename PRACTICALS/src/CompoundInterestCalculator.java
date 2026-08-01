/*Compound Interest Calculator with Variable Contributions
Create not just a simple calculator, but one that:
Handles irregular contribution schedules (arrays of dates/amounts)
Accounts for changing interest rates over time
Calculates tax implications at different brackets
Compares multiple investment scenarios side-by-side
Projects inflation-adjusted future value*/

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

// Main Compound Interest Calculator
public class CompoundInterestCalculator {

    public static void main(String[] args) {
        CompoundInterestCalculator calc = new CompoundInterestCalculator();

        // Example: Irregular contributions with changing interest rates
        List<Contribution> contributions = Arrays.asList(
                new Contribution(LocalDate.of(2024, 1, 1), 5000),
                new Contribution(LocalDate.of(2024, 3, 15), 3000),
                new Contribution(LocalDate.of(2024, 6, 30), 7000),
                new Contribution(LocalDate.of(2024, 9, 10), 2000),
                new Contribution(LocalDate.of(2024, 11, 20), 4500)
        );

        List<InterestRatePeriod> rateSchedule = Arrays.asList(
                new InterestRatePeriod(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 6, 30), 0.05),
                new InterestRatePeriod(LocalDate.of(2024, 7, 1), LocalDate.of(2024, 12, 31), 0.055)
        );

        TaxBracket[] taxBrackets = {
                new TaxBracket(0, 50000, 0.10),
                new TaxBracket(50000, 100000, 0.20),
                new TaxBracket(100000, Double.MAX_VALUE, 0.30)
        };

        InvestmentScenario scenario1 = new InvestmentScenario("Aggressive Growth",
                contributions, rateSchedule, 0.03, taxBrackets);

        InvestmentScenario scenario2 = new InvestmentScenario("Conservative",
                contributions, rateSchedule, 0.02, taxBrackets);

        List<InvestmentScenario> scenarios = Arrays.asList(scenario1, scenario2);

        // Compare scenarios
        calc.compareScenarios(scenarios, LocalDate.of(2025, 12, 31));
    }

    public void compareScenarios(List<InvestmentScenario> scenarios, LocalDate endDate) {
        System.out.println("=== COMPOUND INTEREST CALCULATOR ===\n");

        for (InvestmentScenario scenario : scenarios) {
            System.out.println("Scenario: " + scenario.name);
            System.out.println("=====================================");

            calculateDetailedProjection(scenario, endDate);
            System.out.println();
        }
    }

    public void calculateDetailedProjection(InvestmentScenario scenario, LocalDate endDate) {
        double nominalValue = 0;
        double inflationAdjustedValue = 0;
        double totalContributions = 0;
        double totalTaxPaid = 0;

        List<ProjectionPoint> projections = new ArrayList<>();
        LocalDate currentDate = scenario.contributions.get(0).date;

        // Sort contributions and rates by date
        scenario.contributions.sort((a, b) -> a.date.compareTo(b.date));
        scenario.rateSchedule.sort((a, b) -> a.startDate.compareTo(b.startDate));

        int contribIndex = 0;
        int rateIndex = 0;

        while (currentDate.isBefore(endDate)) {
            // Add any contributions on this date
            while (contribIndex < scenario.contributions.size() &&
                    scenario.contributions.get(contribIndex).date.equals(currentDate)) {
                Contribution contrib = scenario.contributions.get(contribIndex);
                nominalValue += contrib.amount;
                totalContributions += contrib.amount;
                contribIndex++;
            }

            // Calculate days until next event (contribution or rate change or end date)
            LocalDate nextDate = endDate;
            if (contribIndex < scenario.contributions.size()) {
                nextDate = minDate(nextDate, scenario.contributions.get(contribIndex).date);
            }
            if (rateIndex < scenario.rateSchedule.size() - 1) {
                nextDate = minDate(nextDate, scenario.rateSchedule.get(rateIndex + 1).startDate);
            }

            long daysBetween = ChronoUnit.DAYS.between(currentDate, nextDate);
            double currentRate = scenario.rateSchedule.get(rateIndex).rate;

            // Apply compound interest for the period
            double growth = nominalValue * Math.pow(1 + currentRate, daysBetween / 365.0) - nominalValue;
            nominalValue += growth;

            // Calculate inflation-adjusted value
            inflationAdjustedValue = nominalValue / Math.pow(1 + scenario.inflationRate,
                    ChronoUnit.DAYS.between(scenario.contributions.get(0).date, nextDate) / 365.0);

            // Calculate tax implications
            double annualGain = growth;
            double taxOwed = calculateTax(annualGain, scenario.taxBrackets);
            totalTaxPaid += taxOwed;

            projections.add(new ProjectionPoint(nextDate, nominalValue, inflationAdjustedValue,
                    growth, totalContributions, totalTaxPaid));

            currentDate = nextDate;
            if (rateIndex < scenario.rateSchedule.size() - 1 &&
                    currentDate.equals(scenario.rateSchedule.get(rateIndex + 1).startDate)) {
                rateIndex++;
            }
        }

        // Display projections
        System.out.printf("%-12s %15s %15s %12s %12s %12s%n",
                "Date", "Nominal Value", "Real Value", "Growth", "Contributions", "Tax Paid");
        System.out.println("----------------------------------------------------------------------------------------");

        for (ProjectionPoint point : projections) {
            System.out.printf("%-12s %15.2f %15.2f %12.2f %12.2f %12.2f%n",
                    point.date, point.nominalValue, point.inflationAdjustedValue,
                    point.growth, point.totalContributions, point.totalTaxPaid);
        }

        System.out.println("\nFinal Statistics:");
        System.out.printf("Total Contributions: $%.2f%n", totalContributions);
        System.out.printf("Total Growth: $%.2f%n", nominalValue - totalContributions);
        System.out.printf("Total Tax Paid: $%.2f%n", totalTaxPaid);
        System.out.printf("After-Tax Return: $%.2f%n", nominalValue - totalContributions - totalTaxPaid);
        System.out.printf("Inflation-Adjusted Value: $%.2f%n", inflationAdjustedValue);
        System.out.printf("Real Return (after inflation): $%.2f%n",
                inflationAdjustedValue - totalContributions);
    }

    private double calculateTax(double gain, TaxBracket[] brackets) {
        double remainingGain = gain;
        double tax = 0;

        for (TaxBracket bracket : brackets) {
            double taxableInBracket = Math.min(remainingGain, bracket.upperBound - bracket.lowerBound);
            if (taxableInBracket > 0) {
                tax += taxableInBracket * bracket.rate;
                remainingGain -= taxableInBracket;
            }
            if (remainingGain <= 0) break;
        }

        return tax;
    }

    private LocalDate minDate(LocalDate d1, LocalDate d2) {
        return d1.isBefore(d2) ? d1 : d2;
    }
}

// Data classes
class Contribution {
    LocalDate date;
    double amount;

    Contribution(LocalDate date, double amount) {
        this.date = date;
        this.amount = amount;
    }
}

class InterestRatePeriod {
    LocalDate startDate;
    LocalDate endDate;
    double rate;

    InterestRatePeriod(LocalDate startDate, LocalDate endDate, double rate) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.rate = rate;
    }
}

class TaxBracket {
    double lowerBound;
    double upperBound;
    double rate;

    TaxBracket(double lowerBound, double upperBound, double rate) {
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.rate = rate;
    }
}

class InvestmentScenario {
    String name;
    List<Contribution> contributions;
    List<InterestRatePeriod> rateSchedule;
    double inflationRate;
    TaxBracket[] taxBrackets;

    InvestmentScenario(String name, List<Contribution> contributions,
                       List<InterestRatePeriod> rateSchedule, double inflationRate,
                       TaxBracket[] taxBrackets) {
        this.name = name;
        this.contributions = new ArrayList<>(contributions);
        this.rateSchedule = new ArrayList<>(rateSchedule);
        this.inflationRate = inflationRate;
        this.taxBrackets = taxBrackets;
    }
}

class ProjectionPoint {
    LocalDate date;
    double nominalValue;
    double inflationAdjustedValue;
    double growth;
    double totalContributions;
    double totalTaxPaid;

    ProjectionPoint(LocalDate date, double nominalValue, double inflationAdjustedValue,
                    double growth, double totalContributions, double totalTaxPaid) {
        this.date = date;
        this.nominalValue = nominalValue;
        this.inflationAdjustedValue = inflationAdjustedValue;
        this.growth = growth;
        this.totalContributions = totalContributions;
        this.totalTaxPaid = totalTaxPaid;
    }
}