package kg.eldik.payment.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record DailyPaymentReport(LocalDate date, List<RecipientPaymentSummary> recipients) {
    public DailyPaymentReport {
        Objects.requireNonNull(date);
        recipients = List.copyOf(recipients);
    }
}
