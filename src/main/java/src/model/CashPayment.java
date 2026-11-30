package src.model;

public class CashPayment extends Payment {

    
    public static final String NO_REFERENCE = "N/A";

    
    public CashPayment(double amount, String paymentDate, String status) {
        super(amount, paymentDate, status, NO_REFERENCE);
    }

    
    public CashPayment(double amount, String paymentDate,
                       String status, String referenceNo) {
        super(amount, paymentDate, status,
              referenceNo == null || referenceNo.isBlank()
                      ? NO_REFERENCE
                      : referenceNo);
    }

    @Override
    public void processPayment() {
        System.out.println("\n--- Processing Cash Payment ---");
        System.out.println("Amount: P" + getAmount());
        System.out.println("Date: " + getPaymentDate());
        System.out.println("Status: " + getStatus());
        System.out.println("Cash payment has no reference number.");
    }
}