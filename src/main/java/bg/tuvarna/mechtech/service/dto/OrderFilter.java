package bg.tuvarna.mechtech.service.dto;

import bg.tuvarna.mechtech.model.enums.OrderStatus;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Филтър за търсене на поръчки - всички полета са по избор. */
public record OrderFilter(
        OrderStatus status,
        Long mechanicId,
        Long carId,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

    public static OrderFilter empty() {
        return new OrderFilter(null, null, null, null, null);
    }
}
