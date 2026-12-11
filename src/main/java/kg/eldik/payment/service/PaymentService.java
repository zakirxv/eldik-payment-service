package kg.eldik.payment.service;

import kg.eldik.payment.catalog.ServiceCatalog;
import kg.eldik.payment.model.DailyPaymentReport;
import kg.eldik.payment.model.Payment;
import kg.eldik.payment.model.PaymentStatus;
import kg.eldik.payment.model.RecipientPaymentSummary;
import kg.eldik.payment.model.ServiceDefinition;
import kg.eldik.payment.model.StatusChange;
import kg.eldik.payment.repository.PaymentRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Pattern;

public final class PaymentService {
    private static final Pattern TIN_PATTERN = Pattern.compile("[0-9]{14}");

    private final ServiceCatalog serviceCatalog;
    private final PaymentRepository paymentRepository;
    private final CommissionCalculator commissionCalculator;
    private final Clock clock;

    public PaymentService() {
        this(new ServiceCatalog(), new PaymentRepository(), new CommissionCalculator(), Clock.systemDefaultZone());
    }

    public PaymentService(Clock clock) {
        this(new ServiceCatalog(), new PaymentRepository(), new CommissionCalculator(), clock);
    }

    public PaymentService(ServiceCatalog serviceCatalog, PaymentRepository paymentRepository,
                          CommissionCalculator commissionCalculator, Clock clock) {
        this.serviceCatalog = Objects.requireNonNull(serviceCatalog);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.commissionCalculator = Objects.requireNonNull(commissionCalculator);
        this.clock = Objects.requireNonNull(clock);
    }

    public Payment createPayment(String requestId, String tin, String serviceCode, BigDecimal amount) {
        validateRequestId(requestId);
        validateTin(tin);
        ServiceDefinition service = serviceCatalog.findByCode(serviceCode)
                .orElseThrow(() -> new IllegalArgumentException("serviceCode is invalid: unknown service code"));
        validateAmount(amount);
        if (service.hasFixedAmount() && amount.compareTo(service.fixedAmount()) != 0) {
            throw new IllegalArgumentException("amount is invalid: must equal " + service.fixedAmount());
        }

        var existing = paymentRepository.findByRequestId(requestId);
        if (existing.isPresent()) {
            Payment payment = existing.get();
            boolean same = payment.getTaxpayerIdentificationNumber().equals(tin)
                    && payment.getServiceCode().equals(serviceCode)
                    && payment.getAmount().compareTo(amount) == 0;
            if (same) return payment;
            throw new IllegalArgumentException("requestId is already used with different payment data");
        }

        BigDecimal commission = commissionCalculator.calculate(amount);
        LocalDateTime now = LocalDateTime.now(clock);
        Payment payment = new Payment(requestId, tin, serviceCode, service.recipient(), amount,
                commission, amount.add(commission), now);
        paymentRepository.save(payment);
        return payment;
    }

    private void validateRequestId(String requestId) {
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("requestId is invalid: must not be empty or blank");
        }
    }

    private void validateTin(String tin) {
        if (tin == null || !TIN_PATTERN.matcher(tin).matches()) {
            throw new IllegalArgumentException("tin is invalid: must contain exactly 14 digits (0-9)");
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null) throw new IllegalArgumentException("amount is invalid: must be provided");
        if (amount.signum() <= 0) throw new IllegalArgumentException("amount is invalid: must be greater than zero");
        if (amount.scale() > 2) throw new IllegalArgumentException("amount is invalid: must have no more than two decimal places");
    }

    public Payment getPayment(UUID id) {
        Objects.requireNonNull(id, "id must not be null");
        return paymentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + id));
    }

    public void markPaid(UUID id) { getPayment(id).markPaid(LocalDateTime.now(clock)); }
    public void markFailed(UUID id) { getPayment(id).markFailed(LocalDateTime.now(clock)); }
    public void refund(UUID id) { getPayment(id).refund(LocalDateTime.now(clock)); }

    public DailyPaymentReport getDailyReport(LocalDate date) {
        Objects.requireNonNull(date, "date must not be null");
        Map<String, Aggregate> totals = new TreeMap<>(Comparator.naturalOrder());
        for (Payment payment : paymentRepository.findAll()) {
            if (payment.getStatus() != PaymentStatus.PAID) continue;
            boolean paidOnDate = payment.getStatusHistory().stream()
                    .anyMatch(change -> change.toStatus() == PaymentStatus.PAID
                            && change.changedAt().toLocalDate().equals(date));
            if (!paidOnDate) continue;
            Aggregate aggregate = totals.computeIfAbsent(payment.getRecipient(), ignored -> new Aggregate());
            aggregate.count++;
            aggregate.amount = aggregate.amount.add(payment.getAmount());
        }
        var summaries = totals.entrySet().stream()
                .map(entry -> new RecipientPaymentSummary(entry.getKey(), entry.getValue().count, entry.getValue().amount))
                .toList();
        return new DailyPaymentReport(date, summaries);
    }

    private static final class Aggregate {
        private long count;
        private BigDecimal amount = BigDecimal.ZERO;
    }
}
