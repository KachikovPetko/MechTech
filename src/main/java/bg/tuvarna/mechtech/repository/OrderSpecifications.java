package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.service.dto.OrderFilter;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** Динамично построяване на заявката за поръчки според попълнените филтри. */
public final class OrderSpecifications {

    private OrderSpecifications() {
    }

    public static Specification<RepairOrder> matching(OrderFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.mechanicId() != null) {
                predicates.add(cb.equal(root.get("mechanic").get("id"), filter.mechanicId()));
            }
            if (filter.carId() != null) {
                predicates.add(cb.equal(root.get("car").get("id"), filter.carId()));
            }
            if (filter.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.from().atStartOfDay()));
            }
            if (filter.to() != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), filter.to().plusDays(1).atStartOfDay()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
