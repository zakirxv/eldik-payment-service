package kg.eldik.payment.model;

import java.math.BigDecimal;
import java.util.Objects;

public record ServiceDefinition(String code, String name, String recipient, BigDecimal fixedAmount) {
    public ServiceDefinition {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(recipient, "recipient must not be null");
        if (fixedAmount != null && fixedAmount.signum() <= 0) {
            throw new IllegalArgumentException("fixedAmount must be positive");
        }
    }

    public boolean hasFixedAmount() {
        return fixedAmount != null;
    }
}
