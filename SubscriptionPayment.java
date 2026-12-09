import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SubscriptionPayment {
    public static final String NCBA_ACCOUNT_NUMBER = "2001161010016071";
    public static final String BANK_NAME = "NCBA Bank";
    public static final double SUBSCRIPTION_FEE_RWF = 500.0;

    private int id;
    private int userId;
    private String paymentChannel; // MTN MoMo, Airtel Money, Bank Transfer
    private String transactionRef;
    private double amount;
    private String paidAt;

    public SubscriptionPayment(int id, int userId, String paymentChannel, String transactionRef) {
        this.id = id;
        this.userId = userId;
        this.paymentChannel = paymentChannel;
        this.transactionRef = transactionRef;
        this.amount = SUBSCRIPTION_FEE_RWF;
        this.paidAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public String getPaymentChannel() { return paymentChannel; }
    public String getTransactionRef() { return transactionRef; }
    public double getAmount() { return amount; }
    public String getPaidAt() { return paidAt; }
}