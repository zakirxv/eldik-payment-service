package kg.eldik.payment.service;

import kg.eldik.payment.catalog.ServiceCatalog;
import kg.eldik.payment.model.Payment;
import kg.eldik.payment.model.PaymentStatus;
import kg.eldik.payment.model.ServiceDefinition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PaymentServiceTest {
    private static final String TIN = "01234567890123";
    private static final Instant NOW = Instant.parse("2026-12-10T08:30:00Z");
    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = new PaymentService(Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void catalogHasExactlyFourCaseSensitiveServices() {
        ServiceCatalog catalog = new ServiceCatalog();
        assertEquals(4, catalog.size());
        assertTrue(catalog.findByCode("FINE_TRAFFIC").isPresent());
        assertTrue(catalog.findByCode("fine_traffic").isEmpty());
        assertTrue(catalog.findByCode(null).isEmpty());
        ServiceDefinition passport = catalog.findByCode("GOV_FEE_PASSPORT").orElseThrow();
        assertEquals("Госпошлина за выдачу паспорта", passport.name());
        assertEquals("Паспортная служба", passport.recipient());
        assertEquals(0, passport.fixedAmount().compareTo(new BigDecimal("500.00")));
        assertFalse(catalog.findByCode("TAX_PROPERTY").orElseThrow().hasFixedAmount());
    }

    @Test
    void validatesRequestIdTinAndServiceCode() {
        assertInvalid("requestId", () -> create("  ", TIN, "TAX_PROPERTY", "10.00"));
        assertInvalid("tin", () -> create("r1", "123", "TAX_PROPERTY", "10.00"));
        assertInvalid("tin", () -> create("r1-long", "012345678901234", "TAX_PROPERTY", "10.00"));
        assertInvalid("tin", () -> create("r2", "0123456789012A", "TAX_PROPERTY", "10.00"));
        assertInvalid("tin", () -> create("r2-space", "0123456789012  ", "TAX_PROPERTY", "10.00"));
        assertInvalid("serviceCode", () -> create("r3", TIN, "fine_traffic", "10.00"));
    }

    @Test
    void validatesPositivePresentAndAtMostTwoScaleAmount() {
        assertInvalid("amount", () -> service.createPayment("a", TIN, "TAX_PROPERTY", null));
        assertInvalid("amount", () -> create("b", TIN, "TAX_PROPERTY", "0"));
        assertInvalid("amount", () -> create("c", TIN, "TAX_PROPERTY", "-1.00"));
        assertInvalid("amount", () -> create("d", TIN, "TAX_PROPERTY", "100.505"));
        assertInvalid("amount", () -> create("e", TIN, "TAX_PROPERTY", "100.500"));
        assertEquals(new BigDecimal("100.5"), create("valid-scale-one", TIN, "TAX_PROPERTY", "100.5").getAmount());
        assertEquals(new BigDecimal("100.50"), create("f", TIN, "TAX_PROPERTY", "100.50").getAmount());
    }

    @Test
    void fixedAmountUsesNumericalEqualityAndArbitraryServiceAcceptsAmount() {
        assertEquals(0, create("fixed", TIN, "GOV_FEE_PASSPORT", "500").getAmount().compareTo(new BigDecimal("500.00")));
        assertEquals(0, create("fixed2", TIN, "GOV_FEE_DRIVER_LICENSE", "1200.0").getAmount().compareTo(new BigDecimal("1200.00")));
        assertInvalid("amount", () -> create("wrong", TIN, "GOV_FEE_PASSPORT", "500.01"));
        assertEquals("Служба транспорта", create("fine", TIN, "FINE_TRAFFIC", "42.00").getRecipient());
    }

    @Test
    void failedValidationDoesNotReserveRequestIdAndReportsFirstProblem() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> create("reuse", "bad", "missing", "0"));
        assertTrue(error.getMessage().contains("tin"));
        Payment payment = create("reuse", TIN, "TAX_PROPERTY", "10.00");
        assertNotNull(payment);
    }

    @Test
    void calculatesAllCommissionExamples() {
        assertMoney("0.01", "10.00", "10.01");
        assertMoney("500.00", "10.00", "510.00");
        assertMoney("1000.00", "10.00", "1010.00");
        assertMoney("1234.50", "12.35", "1246.85");
        assertMoney("2500.00", "25.00", "2525.00");
    }

    @Test
    void idempotencyReturnsExistingPaymentOrRejectsChangedData() {
        Payment original = create("same", TIN, "GOV_FEE_PASSPORT", "500");
        assertSame(original, create("same", TIN, "GOV_FEE_PASSPORT", "500.00"));
        assertThrows(IllegalArgumentException.class, () -> create("same", "11234567890123", "GOV_FEE_PASSPORT", "500.00"));
        assertThrows(IllegalArgumentException.class, () -> create("same", TIN, "TAX_PROPERTY", "500.00"));
        assertThrows(IllegalArgumentException.class, () -> create("same", TIN, "GOV_FEE_PASSPORT", "501.00"));
        assertEquals(original, service.getPayment(original.getId()));
    }

    @Test
    void storesCreationAndTransitionHistoryAndEnforcesTransitions() {
        Payment payment = create("state", TIN, "TAX_PROPERTY", "100.00");
        assertEquals(PaymentStatus.CREATED, payment.getStatus());
        assertEquals(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC), payment.getCreatedAt());
        assertEquals(1, payment.getStatusHistory().size());
        assertNull(payment.getStatusHistory().getFirst().fromStatus());
        assertEquals(PaymentStatus.CREATED, payment.getStatusHistory().getFirst().toStatus());
        assertRejectedWithoutChange(payment, () -> service.refund(payment.getId()));
        service.markPaid(payment.getId());
        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals(2, payment.getStatusHistory().size());
        assertEquals(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC), payment.getStatusHistory().get(1).changedAt());
        assertRejectedWithoutChange(payment, () -> service.markPaid(payment.getId()));
        assertRejectedWithoutChange(payment, () -> service.markFailed(payment.getId()));
        service.refund(payment.getId());
        assertRejectedWithoutChange(payment, () -> service.markPaid(payment.getId()));
        assertRejectedWithoutChange(payment, () -> service.refund(payment.getId()));
        assertEquals(3, payment.getStatusHistory().size());
        assertThrows(IllegalArgumentException.class, () -> service.getPayment(UUID.randomUUID()));
    }

    @Test
    void failedPaymentCannotTransitionAndMissingPaymentCannotChangeStatus() {
        Payment payment = create("failed", TIN, "TAX_PROPERTY", "100.00");
        service.markFailed(payment.getId());
        assertRejectedWithoutChange(payment, () -> service.markPaid(payment.getId()));
        assertRejectedWithoutChange(payment, () -> service.refund(payment.getId()));
        assertRejectedWithoutChange(payment, () -> service.markFailed(payment.getId()));
        assertEquals(2, payment.getStatusHistory().size());
        assertThrows(IllegalArgumentException.class, () -> service.markFailed(UUID.randomUUID()));
    }

    @Test
    void reportIsEmptyWhenThereAreNoPayments() {
        assertTrue(service.getDailyReport(LocalDate.of(2026, 12, 10)).recipients().isEmpty());
    }

    @Test
    void reportUsesPaidTransitionDateRatherThanCreationDate() {
        MutableClock clock = new MutableClock(NOW);
        PaymentService serviceWithMutableClock = new PaymentService(clock);
        Payment payment = serviceWithMutableClock.createPayment("cross-date", TIN, "TAX_PROPERTY", new BigDecimal("20.00"));
        clock.setInstant(Instant.parse("2026-12-11T00:05:00Z"));
        serviceWithMutableClock.markPaid(payment.getId());

        assertTrue(serviceWithMutableClock.getDailyReport(LocalDate.of(2026, 12, 10)).recipients().isEmpty());
        assertEquals(1, serviceWithMutableClock.getDailyReport(LocalDate.of(2026, 12, 11)).recipients().size());
    }

    @Test
    void reportGroupsSortedPaidPaymentsAndExcludesRefundedAndOtherDates() {
        Payment property = create("property", TIN, "TAX_PROPERTY", "15.50");
        Payment fine = create("fine-report", TIN, "FINE_TRAFFIC", "7.25");
        Payment passport = create("passport-report", TIN, "GOV_FEE_PASSPORT", "500.00");
        Payment refunded = create("refund-report", TIN, "TAX_PROPERTY", "99.00");
        service.markPaid(property.getId());
        service.markPaid(fine.getId());
        service.markPaid(passport.getId());
        service.markPaid(refunded.getId());
        service.refund(refunded.getId());

        var report = service.getDailyReport(LocalDate.of(2026, 12, 10));
        assertEquals(3, report.recipients().size());
        assertEquals("Налоговая служба", report.recipients().get(0).recipient());
        assertEquals(1, report.recipients().get(0).paymentCount());
        assertEquals(0, report.recipients().get(0).totalAmount().compareTo(new BigDecimal("15.50")));
        assertEquals("Паспортная служба", report.recipients().get(1).recipient());
        assertEquals("Служба транспорта", report.recipients().get(2).recipient());
        assertEquals(0, report.recipients().get(2).totalAmount().compareTo(new BigDecimal("7.25")));
        assertTrue(service.getDailyReport(LocalDate.of(2026, 12, 11)).recipients().isEmpty());
        assertTrue(service.getDailyReport(LocalDate.of(2026, 12, 9)).recipients().isEmpty());
    }

    @Test
    void reportAggregatesDifferentServicesForSameRecipient() {
        Payment first = create("agg1", TIN, "FINE_TRAFFIC", "7.25");
        Payment second = create("agg2", TIN, "GOV_FEE_DRIVER_LICENSE", "1200.00");
        service.markPaid(first.getId());
        service.markPaid(second.getId());
        var rows = service.getDailyReport(LocalDate.of(2026, 12, 10)).recipients();
        assertEquals(1, rows.size());
        assertEquals(2, rows.getFirst().paymentCount());
        assertEquals(0, rows.getFirst().totalAmount().compareTo(new BigDecimal("1207.25")));
    }

    private void assertMoney(String amount, String commission, String total) {
        Payment payment = create("money-" + amount, TIN, "TAX_PROPERTY", amount);
        assertEquals(0, payment.getCommission().compareTo(new BigDecimal(commission)));
        assertEquals(0, payment.getTotalAmount().compareTo(new BigDecimal(total)));
    }

    private Payment create(String requestId, String tin, String code, String amount) {
        return service.createPayment(requestId, tin, code, new BigDecimal(amount));
    }

    private void assertInvalid(String field, Runnable action) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, action::run);
        assertTrue(error.getMessage().contains(field), error.getMessage());
    }

    private void assertRejectedWithoutChange(Payment payment, Runnable action) {
        PaymentStatus statusBefore = payment.getStatus();
        var historyBefore = payment.getStatusHistory();
        assertThrows(IllegalStateException.class, action::run);
        assertEquals(statusBefore, payment.getStatus());
        assertEquals(historyBefore, payment.getStatusHistory());
    }

    private static final class MutableClock extends Clock {
        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        void setInstant(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            if (!ZoneOffset.UTC.equals(zone)) throw new UnsupportedOperationException("Only UTC is supported in this test clock");
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
