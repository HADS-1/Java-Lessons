import java.time.LocalDateTime;

public class TransactionImpl extends Transaction {
    public TransactionImpl(double amount, LocalDateTime timestamp) {
        super(amount, timestamp);
    }
}
