package kg.eldik.payment.model;

import java.time.LocalDateTime;
import java.util.Objects;

public record StatusChange(LocalDateTime changedAt, PaymentStatus fromStatus, PaymentStatus toStatus) {
    public StatusChange {
        Objects.requireNonNull(changedAt, "changedAt must not be null");
        Objects.requireNonNull(toStatus, "toStatus must not be null");
    }
}
