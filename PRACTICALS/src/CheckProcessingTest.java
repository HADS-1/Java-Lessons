// Test the system
public class CheckProcessingTest {
    public static void main(String[] args) {
        CheckProcessingSimulator processor = new CheckProcessingSimulator();

        // Test Case 1: Valid personal check
        CheckImage check1 = new CheckImage(
                "routing:123456789 account:123456789 check:1001",
                150.00,
                "One hundred fifty dollars and 00/100",
                "signature_data",
                "1001",
                CheckType.PERSONAL
        );

        ProcessingResult result1 = processor.processCheck(check1);
        System.out.println("Check 1 Result: " + result1.status + " - " + result1.message);
        System.out.println("Hold: " + result1.holdDays + " days - " + result1.holdReason);

        // Test Case 2: Large amount check
        CheckImage check2 = new CheckImage(
                "routing:123456789 account:987654321 check:2001",
                7500.00,
                "Seven thousand five hundred dollars and 00/100",
                "signature_data_2",
                "2001",
                CheckType.PERSONAL
        );

        ProcessingResult result2 = processor.processCheck(check2);
        System.out.println("\nCheck 2 Result: " + result2.status + " - " + result2.message);
        System.out.println("Hold: " + result2.holdDays + " days - " + result2.holdReason);

        // Test Case 3: Cashier's check (no hold)
        CheckImage check3 = new CheckImage(
                "routing:123456789 account:555555555 check:3001",
                5000.00,
                "Five thousand dollars and 00/100",
                "signature_data_3",
                "3001",
                CheckType.CASHIER
        );

        ProcessingResult result3 = processor.processCheck(check3);
        System.out.println("\nCheck 3 Result: " + result3.status + " - " + result3.message);
        System.out.println("Hold: " + result3.holdDays + " days - " + result3.holdReason);

        processor.generateReport();
    }
}
