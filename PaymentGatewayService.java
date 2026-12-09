import java.util.UUID;

public class PaymentGatewayService {
    public static final String BANK_NAME = "NCBA Bank";
    public static final String NCBA_ACCOUNT = "2001161010016071";
    public static final double FEE_RWF = 500.0;

    public static String dispatchPaymentPromptToPhone(String payerPhone, String channel) {
        String cleanPhone = payerPhone.replaceAll("\\s+", "");
        if (cleanPhone.length() < 10) {
            return null;
        }
        String prefix = channel.contains("MTN") ? "MOMO-" : (channel.contains("Airtel") ? "AIRTEL-" : "BANK-");
        return prefix + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}