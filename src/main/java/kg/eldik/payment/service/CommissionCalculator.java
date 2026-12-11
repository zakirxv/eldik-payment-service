package kg.eldik.payment.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public final class CommissionCalculator {
    private static final BigDecimal RATE = new BigDecimal("0.01");
    private static final BigDecimal MINIMUM = new BigDecimal("10.00");

    public BigDecimal calculate(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount must not be null");
        BigDecimal calculated = amount.multiply(RATE).setScale(2, RoundingMode.HALF_UP);
        return calculated.max(MINIMUM);
    }
}
