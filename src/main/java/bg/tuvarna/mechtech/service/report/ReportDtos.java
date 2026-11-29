package bg.tuvarna.mechtech.service.report;

import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Specialization;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Резултатите от справките - прости record-и, пълнят се директно от JPQL заявките. */
public final class ReportDtos {

    private ReportDtos() {
    }

    public record StatusCount(OrderStatus status, long count) {
    }

    /** Колко е изписано от дадена част за периода. */
    public record PartConsumption(Long partId, String partNumber, String name, long quantity, BigDecimal revenue) {
    }

    /** Колко е доставено от дадена част за периода. */
    public record PartReceived(Long partId, String partNumber, String name, long quantity, BigDecimal cost) {
    }

    /** Ред за наличностите: текуща наличност + движение за периода. */
    public record PartStockRow(Long partId, String partNumber, String name, int inStock, int minQuantity,
                               long received, long consumed) {
        public boolean lowStock() {
            return inStock <= minQuantity;
        }
    }

    public record RevenueSummary(long orders, BigDecimal labor, BigDecimal parts, BigDecimal total) {
        public BigDecimal averagePerOrder() {
            return orders == 0 ? BigDecimal.ZERO
                    : total.divide(BigDecimal.valueOf(orders), 2, java.math.RoundingMode.HALF_UP);
        }
    }

    public record DailyRevenue(LocalDate date, BigDecimal labor, BigDecimal parts, BigDecimal total) {
    }

    /** Натовареност на механик за периода. */
    public record MechanicLoad(Long mechanicId, String name, Specialization specialization,
                               long completedOrders, BigDecimal hours, BigDecimal laborRevenue,
                               long activeOrders, int maxActiveOrders) {
        public int loadPercent() {
            return (int) Math.min(100, Math.round(activeOrders * 100.0 / Math.max(1, maxActiveOrders)));
        }
    }

    public record Period(LocalDate from, LocalDate to) {
        public static Period of(LocalDate from, LocalDate to) {
            LocalDate end = to != null ? to : LocalDate.now();
            LocalDate start = from != null ? from : end.minusDays(30);
            if (start.isAfter(end)) {
                LocalDate tmp = start;
                start = end;
                end = tmp;
            }
            return new Period(start, end);
        }
    }
}
