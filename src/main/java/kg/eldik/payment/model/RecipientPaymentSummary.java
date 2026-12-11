package kg.eldik.payment.model;

import java.math.BigDecimal;
import java.util.Objects;

public record RecipientPaymentSummary(String recipient, long paymentCount, BigDecimal totalAmount) {
    public RecipientPaymentSummary {
        Objects.requireNonNull(recipient);
        Objects.requireNonNull(totalAmount);
    }
}
