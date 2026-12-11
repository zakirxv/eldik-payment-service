package kg.eldik.payment.repository;

import kg.eldik.payment.model.Payment;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class PaymentRepository {
    private final Map<UUID, Payment> paymentsById = new HashMap<>();
    private final Map<String, Payment> paymentsByRequestId = new HashMap<>();

    public Optional<Payment> findById(UUID id) {
        return Optional.ofNullable(paymentsById.get(id));
    }

    public Optional<Payment> findByRequestId(String requestId) {
        return Optional.ofNullable(paymentsByRequestId.get(requestId));
    }

    public void save(Payment payment) {
        if (paymentsByRequestId.containsKey(payment.getRequestId()) || paymentsById.containsKey(payment.getId())) {
            throw new IllegalStateException("Payment or request ID already exists");
        }
        paymentsById.put(payment.getId(), payment);
        paymentsByRequestId.put(payment.getRequestId(), payment);
    }

    public java.util.Collection<Payment> findAll() {
        return java.util.List.copyOf(paymentsById.values());
    }
}
