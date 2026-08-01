/*Bank Statement Parser & Categorizer
Parse raw bank statement data (simulated as multi-line strings) and:
Extract transactions with varying formats
Auto-categorize into 20+ spending categories using keyword matching
Detect recurring subscriptions and bills
Calculate spending patterns by category, day of week, merchant
Flag unusual spending compared to historical averages*/

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;

class Transaction {
    LocalDate date;
    String description;
    double amount;
    boolean isDebit;
    String category;

    public Transaction(double amount, LocalDateTime now) {
    }
}

class Category {
    String name;
    List<String> keywords;

    Category(String name, List<String> keywords) {
        this.name = name;
        this.keywords = keywords;
    }
}

// Test with sample data
public class BankStatementTest {
    public static void main(String[] args) {
        BankStatementParser parser = new BankStatementParser();

        String sampleStatement = """
            01/01/2024,Amazon.com,$-45.99
            01/02/2024,Starbucks #12345,$-5.75
            01/03/2024,Netflix Subscription,$-15.99
            01/05/2024,Shell Gas Station,$-42.50
            01/06/2024,Whole Foods Market,$-87.32
            01/07/2024,Uber Ride,$-24.50
            01/08/2024,Monthly Rent Payment,$-1500.00
            01/09/2024,CVS Pharmacy,$-32.45
            01/10/2024,Payroll Deposit,$+3500.00
            01/12/2024,McDonalds,$-8.99
            01/15/2024,Amazon.com,$-23.50
            01/16/2024,Spotify Premium,$-9.99
            01/18/2024,Target,$-67.80
            01/20/2024,Starbucks,$-4.50
            01/22/2024,Shell Gas Station,$-38.75
            01/25/2024,Amazon.com,$-127.30
            01/28/2024,Netflix Subscription,$-15.99
            02/01/2024,Starbucks,$-5.75
            02/03/2024,Whole Foods,$-94.20
            02/05/2024,Spotify Premium,$-9.99
            02/08/2024,Rent Payment,$-1500.00
            """;

        parser.parseStatement(sampleStatement);
        parser.generateReport();
    }
}