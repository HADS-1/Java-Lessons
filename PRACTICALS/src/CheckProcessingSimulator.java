/**/
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;

public class CheckProcessingSimulator {

    private List<ProcessedCheck> processedChecks;
    private Map<String, Account> accounts;
    private static final double HIGH_AMOUNT_THRESHOLD = 5000;
    private static final double LOW_AMOUNT_THRESHOLD = 100;

    public CheckProcessingSimulator() {
        this.processedChecks = new ArrayList<>();
        this.accounts = new HashMap<>();
        initializeAccounts();
    }

    private void initializeAccounts() {
        accounts.put("123456789", new Account("123456789", "John Doe", 15000.00, 30));
        accounts.put("987654321", new Account("987654321", "Jane Smith", 25000.00, 180));
        accounts.put("555555555", new Account("555555555", "Bob Johnson", 5000.00, 5));
    }

    public ProcessingResult processCheck(CheckImage checkImage) {
        ProcessingResult result = new ProcessingResult();
        result.checkNumber = checkImage.checkNumber;
        result.timestamp = LocalDate.now();

        try {
            // Step 1: Parse MICR line
            MICRData micrData = parseMICRLine(checkImage.micrLine);
            result.routingNumber = micrData.routingNumber;
            result.accountNumber = micrData.accountNumber;
            result.checkNumber = micrData.checkNumber;

            // Step 2: Validate account
            Account account = accounts.get(micrData.accountNumber);
            if (account == null) {
                result.status = ProcessingStatus.REJECTED;
                result.message = "Account not found";
                return result;
            }

            // Step 3: Validate amounts
            boolean amountsMatch = validateAmounts(checkImage.numericAmount, checkImage.writtenAmount);
            if (!amountsMatch) {
                result.status = ProcessingStatus.REJECTED;
                result.message = "Amount mismatch: Numeric=" + checkImage.numericAmount +
                        ", Written=" + checkImage.writtenAmount;
                return result;
            }

            // Step 4: Validate signature
            SignatureValidation signatureResult = validateSignature(checkImage.signatureImage, account);
            if (!signatureResult.valid) {
                result.status = ProcessingStatus.FLAGGED;
                result.message = "Signature verification failed: " + signatureResult.reason;
                result.signatureScore = signatureResult.score;
                return result;
            }

            // Step 5: Check for duplicates
            boolean isDuplicate = detectDuplicate(checkImage);
            if (isDuplicate) {
                result.status = ProcessingStatus.REJECTED;
                result.message = "Duplicate check detected";
                return result;
            }

            // Step 6: Determine hold placement
            HoldInfo holdInfo = determineHoldPlacement(checkImage, account);
            result.holdDays = holdInfo.days;
            result.holdReason = holdInfo.reason;

            // Step 7: Process the check
            boolean processed = processTransaction(account, checkImage.numericAmount);
            if (processed) {
                result.status = ProcessingStatus.APPROVED;
                result.message = "Check approved with " + holdInfo.days + " day hold";
                result.finalAmount = checkImage.numericAmount;

                // Record for duplicate detection
                processedChecks.add(new ProcessedCheck(checkImage, LocalDate.now()));
            } else {
                result.status = ProcessingStatus.REJECTED;
                result.message = "Insufficient funds";
            }

        } catch (Exception e) {
            result.status = ProcessingStatus.ERROR;
            result.message = "Processing error: " + e.getMessage();
        }

        return result;
    }

    private MICRData parseMICRLine(String micrLine) {
        // MICR line format: routing:123456789 account:987654321 check:1234
        MICRData data = new MICRData();

        Pattern routingPattern = Pattern.compile("routing:(\\d{9})");
        Matcher routingMatcher = routingPattern.matcher(micrLine);
        if (routingMatcher.find()) {
            data.routingNumber = routingMatcher.group(1);
        }

        Pattern accountPattern = Pattern.compile("account:(\\d{9})");
        Matcher accountMatcher = accountPattern.matcher(micrLine);
        if (accountMatcher.find()) {
            data.accountNumber = accountMatcher.group(1);
        }

        Pattern checkPattern = Pattern.compile("check:(\\d+)");
        Matcher checkMatcher = checkPattern.matcher(micrLine);
        if (checkMatcher.find()) {
            data.checkNumber = checkMatcher.group(1);
        }

        // Validate check digit
        data.checkDigitValid = validateCheckDigit(data.routingNumber);

        return data;
    }

    private boolean validateCheckDigit(String routingNumber) {
        // ABA routing number check digit validation
        if (routingNumber == null || routingNumber.length() != 9) return false;

        int[] weights = {3, 7, 1, 3, 7, 1, 3, 7};
        int sum = 0;
        for (int i = 0; i < 8; i++) {
            sum += (routingNumber.charAt(i) - '0') * weights[i];
        }

        int checkDigit = (int) Math.ceil(sum / 10.0) * 10 - sum;
        return checkDigit == (routingNumber.charAt(8) - '0');
    }

    private boolean validateAmounts(double numericAmount, String writtenAmount) {
        // Convert written amount to numeric
        double parsedWrittenAmount = parseWrittenAmount(writtenAmount);
        return Math.abs(numericAmount - parsedWrittenAmount) < 0.01;
    }

    private double parseWrittenAmount(String writtenAmount) {
        // Simple parser for written amounts
        // Example: "One hundred fifty dollars and 25/100"
        writtenAmount = writtenAmount.toLowerCase();

        Map<String, Integer> wordValues = new HashMap<>();
        wordValues.put("one", 1); wordValues.put("two", 2); wordValues.put("three", 3);
        wordValues.put("four", 4); wordValues.put("five", 5); wordValues.put("six", 6);
        wordValues.put("seven", 7); wordValues.put("eight", 8); wordValues.put("nine", 9);
        wordValues.put("ten", 10); wordValues.put("eleven", 11); wordValues.put("twelve", 12);
        wordValues.put("thirteen", 13); wordValues.put("fourteen", 14); wordValues.put("fifteen", 15);
        wordValues.put("sixteen", 16); wordValues.put("seventeen", 17); wordValues.put("eighteen", 18);
        wordValues.put("nineteen", 19); wordValues.put("twenty", 20); wordValues.put("thirty", 30);
        wordValues.put("forty", 40); wordValues.put("fifty", 50); wordValues.put("sixty", 60);
        wordValues.put("seventy", 70); wordValues.put("eighty", 80); wordValues.put("ninety", 90);
        wordValues.put("hundred", 100); wordValues.put("thousand", 1000);

        String[] words = writtenAmount.split("[\\s-]+");
        double total = 0;
        double current = 0;

        for (String word : words) {
            if (word.equals("dollars") || word.equals("and")) continue;
            if (word.contains("/")) {
                // Handle cents fraction
                String[] fraction = word.split("/");
                if (fraction.length == 2) {
                    total += Integer.parseInt(fraction[0]) / Double.parseDouble(fraction[1]);
                }
            } else if (wordValues.containsKey(word)) {
                int value = wordValues.get(word);
                if (value == 100) {
                    current *= value;
                } else if (value == 1000) {
                    current *= value;
                    total += current;
                    current = 0;
                } else {
                    current += value;
                }
            }
        }
        total += current;

        return total;
    }

    private SignatureValidation validateSignature(String signatureImage, Account account) {
        SignatureValidation validation = new SignatureValidation();

        // Simulate signature validation (pattern matching)
        // In real system, would use image processing

        if (signatureImage == null || signatureImage.isEmpty()) {
            validation.valid = false;
            validation.reason = "No signature provided";
            validation.score = 0;
            return validation;
        }

        // Simulate signature matching score (0-100)
        Random random = new Random();
        int score = random.nextInt(100);

        // Account history affects required threshold
        int requiredThreshold = account.accountAge > 180 ? 60 : 80;

        validation.valid = score >= requiredThreshold;
        validation.reason = validation.valid ? "Signature verified" : "Signature mismatch";
        validation.score = score;

        return validation;
    }

    private boolean detectDuplicate(CheckImage checkImage) {
        // Check against last 90 days of processed checks
        LocalDate ninetyDaysAgo = LocalDate.now().minusDays(90);

        for (ProcessedCheck processed : processedChecks) {
            if (processed.processedDate.isAfter(ninetyDaysAgo) &&
                    processed.checkImage.checkNumber.equals(checkImage.checkNumber) &&
                    processed.checkImage.numericAmount == checkImage.numericAmount) {
                return true;
            }
        }
        return false;
    }

    private HoldInfo determineHoldPlacement(CheckImage checkImage, Account account) {
        HoldInfo hold = new HoldInfo();

        // Check amount
        if (checkImage.numericAmount > HIGH_AMOUNT_THRESHOLD) {
            hold.days = 7;
            hold.reason = "Large amount > $5000";
        } else if (checkImage.numericAmount < LOW_AMOUNT_THRESHOLD) {
            hold.days = 1;
            hold.reason = "Low amount < $100";
        } else {
            hold.days = 2;
            hold.reason = "Standard hold";
        }

        // Adjust based on account history
        if (account.accountAge < 30) {
            hold.days += 5;
            hold.reason += " - New account";
        }

        if (account.overdraftCount > 3) {
            hold.days += 3;
            hold.reason += " - Previous overdrafts";
        }

        // No hold for government checks or cashier's checks (simplified)
        if (checkImage.checkType == CheckType.CASHIER) {
            hold.days = 0;
            hold.reason = "Cashier's check - no hold";
        }

        return hold;
    }

    private boolean processTransaction(Account account, double amount) {
        if (account.balance >= amount) {
            account.balance -= amount;
            return true;
        }
        account.overdraftCount++;
        return false;
    }

    public void generateReport() {
        System.out.println("\n=== CHECK PROCESSING REPORT ===");
        System.out.printf("Total Checks Processed: %d%n", processedChecks.size());
        System.out.println("\nRecent Processed Checks:");

        for (ProcessedCheck check : processedChecks) {
            System.out.printf("Check #%s - $%.2f - %s - Hold: %d days%n",
                    check.checkImage.checkNumber,
                    check.checkImage.numericAmount,
                    check.processedDate,
                    check.holdDays);
        }
    }
}

// Supporting classes
class CheckImage {
    String micrLine;
    double numericAmount;
    String writtenAmount;
    String signatureImage;
    String checkNumber;
    CheckType checkType;

    public CheckImage(String micrLine, double numericAmount, String writtenAmount,
                      String signatureImage, String checkNumber, CheckType checkType) {
        this.micrLine = micrLine;
        this.numericAmount = numericAmount;
        this.writtenAmount = writtenAmount;
        this.signatureImage = signatureImage;
        this.checkNumber = checkNumber;
        this.checkType = checkType;
    }
}

enum CheckType {
    PERSONAL, BUSINESS, CASHIER, GOVERNMENT
}

class MICRData {
    String routingNumber;
    String accountNumber;
    String checkNumber;
    boolean checkDigitValid;
}

class Account {
    String accountNumber;
    String accountHolder;
    double balance;
    int accountAge; // in days
    int overdraftCount;

    Account(String accountNumber, String accountHolder, double balance, int accountAge) {
        this.accountNumber = accountNumber;
        this.accountHolder = accountHolder;
        this.balance = balance;
        this.accountAge = accountAge;
        this.overdraftCount = 0;
    }
}

class SignatureValidation {
    boolean valid;
    String reason;
    int score;
}

class HoldInfo {
    int days;
    String reason;
}

class ProcessedCheck {
    CheckImage checkImage;
    LocalDate processedDate;
    int holdDays;

    ProcessedCheck(CheckImage checkImage, LocalDate processedDate) {
        this.checkImage = checkImage;
        this.processedDate = processedDate;
    }
}

class ProcessingResult {
    String checkNumber;
    String routingNumber;
    String accountNumber;
    ProcessingStatus status;
    String message;
    double finalAmount;
    int signatureScore;
    int holdDays;
    String holdReason;
    LocalDate timestamp;
}

enum ProcessingStatus {
    APPROVED, REJECTED, FLAGGED, ERROR
}

