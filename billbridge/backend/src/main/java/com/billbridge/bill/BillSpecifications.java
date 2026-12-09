package com. billbridge.bill;

import com.billbridge.entity.Bill;
import com.billbridge.entity.BillStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;
public final class BillSpecifications {

    private BillSpecifications() {}

    /** Only bills that can still receive money are discoverable. */
    public static Specification<Bill> fundable() {
        return (r, q, cb) -> r.get("status").in(BillStatus.APPROVED, BillStatus.PARTIALLY_FUNDED);
    }

    public static Specification<Bill> category(Short id) {
        return id == null ? null : (r, q, cb) -> cb.equal(r.get("category").get("id"), id);
    }

    public static Specification<Bill> region(UUID id) {
        return id == null ? null : (r, q, cb) -> cb.equal(r.get("region").get("id"), id);
    }

    public static Specification<Bill> country(String code) {
        return code == null || code.isBlank() ? null : (r, q, cb) -> cb.equal(r.get("countryCode"), code.toUpperCase());
    }

    public static Specification<Bill> dueWithinDays(Integer days, LocalDate today) {
        return days == null ? null : (r, q, cb) -> cb.lessThanOrEqualTo(r.get("dueDate"), today.plusDays(days));
    }

    public static Specification<Bill> remainingAtLeast(BigDecimal min) {
        return min == null ? null : (r, q, cb) -> cb.greaterThanOrEqualTo(
                cb.diff(r.<BigDecimal>get("amountRequested"), r.<BigDecimal>get("amountFunded")), min);
    }

    public static Specification<Bill> remainingAtMost(BigDecimal max) {
        return max == null ? null : (r, q, cb) -> cb.lessThanOrEqualTo(
                cb.diff(r.<BigDecimal>get("amountRequested"), r.<BigDecimal>get("amountFunded")), max);
    }
}
