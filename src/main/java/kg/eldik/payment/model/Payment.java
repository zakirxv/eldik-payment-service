package kg.eldik.payment.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class Payment {
    private final UUID id;
    private final String requestId;
    private final String taxpayerIdentificationNumber;
    private final String serviceCode;
    private final String recipient;
    private final BigDecimal amount;
    private final BigDecimal commission;
    private final BigDecimal totalAmount;
    private final LocalDateTime createdAt;
    private final List<StatusChange> statusHistory = new ArrayList<>();
    private PaymentStatus status;

    public Payment(String requestId, String taxpayerIdentificationNumber, String serviceCode, String recipient,
                   BigDecimal amount, BigDecimal commission, BigDecimal totalAmount, LocalDateTime createdAt) {
        this.id = UUID.randomUUID();
        this.requestId = Objects.requireNonNull(requestId);
        this.taxpayerIdentificationNumber = Objects.requireNonNull(taxpayerIdentificationNumber);
        this.serviceCode = Objects.requireNonNull(serviceCode);
        this.recipient = Objects.requireNonNull(recipient);
        this.amount = Objects.requireNonNull(amount);
        this.commission = Objects.requireNonNull(commission);
        this.totalAmount = Objects.requireNonNull(totalAmount);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.status = PaymentStatus.CREATED;
        statusHistory.add(new StatusChange(createdAt, null, PaymentStatus.CREATED));
    }

    public void markPaid(LocalDateTime changedAt) {
        transitionTo(PaymentStatus.PAID, changedAt);
    }

    public void markFailed(LocalDateTime changedAt) {
        transitionTo(PaymentStatus.FAILED, changedAt);
    }

    public void refund(LocalDateTime changedAt) {
        transitionTo(PaymentStatus.REFUNDED, changedAt);
    }

    private void transitionTo(PaymentStatus target, LocalDateTime changedAt) {
        Objects.requireNonNull(target, "target status must not be null");
        Objects.requireNonNull(changedAt, "changedAt must not be null");
        boolean allowed = (status == PaymentStatus.CREATED && (target == PaymentStatus.PAID || target == PaymentStatus.FAILED))
                || (status == PaymentStatus.PAID && target == PaymentStatus.REFUNDED);
        if (!allowed) {
            throw new IllegalStateException("Cannot change payment status from " + status + " to " + target);
        }
        statusHistory.add(new StatusChange(changedAt, status, target));
        status = target;
    }

    public UUID getId() { return id; }
    public String getRequestId() { return requestId; }
    public String getTaxpayerIdentificationNumber() { return taxpayerIdentificationNumber; }
    public String getServiceCode() { return serviceCode; }
    public String getRecipient() { return recipient; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getCommission() { return commission; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public PaymentStatus getStatus() { return status; }
    public List<StatusChange> getStatusHistory() { return List.copyOf(statusHistory); }
}
