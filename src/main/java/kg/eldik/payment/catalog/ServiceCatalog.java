package kg.eldik.payment.catalog;

import kg.eldik.payment.model.ServiceDefinition;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ServiceCatalog {
    private final Map<String, ServiceDefinition> services;

    public ServiceCatalog() {
        List<ServiceDefinition> predefined = List.of(
                new ServiceDefinition("GOV_FEE_PASSPORT", "Госпошлина за выдачу паспорта", "Паспортная служба", new BigDecimal("500.00")),
                new ServiceDefinition("GOV_FEE_DRIVER_LICENSE", "Госпошлина за водительское удостоверение", "Служба транспорта", new BigDecimal("1200.00")),
                new ServiceDefinition("FINE_TRAFFIC", "Штраф за нарушение ПДД", "Служба транспорта", null),
                new ServiceDefinition("TAX_PROPERTY", "Налог на имущество", "Налоговая служба", null)
        );
        services = predefined.stream().collect(Collectors.toUnmodifiableMap(ServiceDefinition::code, Function.identity()));
    }

    public Optional<ServiceDefinition> findByCode(String code) {
        if (code == null) return Optional.empty();
        return Optional.ofNullable(services.get(code));
    }

    public int size() {
        return services.size();
    }
}
