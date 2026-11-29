package bg.tuvarna.mechtech.api.dto;

import bg.tuvarna.mechtech.model.*;
import bg.tuvarna.mechtech.model.enums.NotificationType;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.service.dto.MechanicWorkload;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO-та за REST API. Не връщаме JPA обектите директно, за да няма
 * проблеми с lazy зареждането и за да не изтичат вътрешни полета (пароли и т.н.).
 */
public final class ApiDtos {

    private ApiDtos() {
    }

    @Schema(description = "Ремонтна поръчка - кратка информация")
    public record OrderDto(Long id, String licensePlate, String car, String customer, String customerPhone,
                           Integer mileage, String problemDescription, Priority priority, OrderStatus status,
                           Specialization requiredSpecialization, String mechanic,
                           LocalDateTime createdAt, LocalDateTime dueDate, LocalDateTime completedAt,
                           boolean overdue, BigDecimal laborTotal, BigDecimal partsTotal, BigDecimal totalAmount) {

        public static OrderDto from(RepairOrder o) {
            return new OrderDto(o.getId(), o.getCar().getLicensePlate(), o.getCar().getMake() + " " + o.getCar().getModel(),
                    o.getCar().getOwner().getFullName(), o.getCar().getOwner().getPhone(), o.getMileage(),
                    o.getProblemDescription(), o.getPriority(), o.getStatus(), o.getRequiredSpecialization(),
                    o.getMechanic() != null ? o.getMechanic().getUser().getFullName() : null,
                    o.getCreatedAt(), o.getDueDate(), o.getCompletedAt(), o.isOverdue(),
                    o.getLaborTotal(), o.getPartsTotal(), o.getTotalAmount());
        }
    }

    public record LaborDto(Long id, String description, BigDecimal hours, BigDecimal hourlyRate, BigDecimal total) {
        public static LaborDto from(LaborEntry l) {
            return new LaborDto(l.getId(), l.getDescription(), l.getHours(), l.getHourlyRate(), l.getTotal());
        }
    }

    public record UsedPartDto(Long id, String partNumber, String name, int quantity, BigDecimal unitPrice, BigDecimal total) {
        public static UsedPartDto from(OrderPart p) {
            return new UsedPartDto(p.getId(), p.getPart().getPartNumber(), p.getPart().getName(), p.getQuantity(),
                    p.getUnitPrice(), p.getTotal());
        }
    }

    @Schema(description = "Ремонтна поръчка с диагностика, труд и части")
    public record OrderDetailsDto(OrderDto order, String diagnosis, String aiSuggestion,
                                  List<LaborDto> labor, List<UsedPartDto> parts) {
        public static OrderDetailsDto from(RepairOrder o) {
            return new OrderDetailsDto(OrderDto.from(o), o.getDiagnosis(), o.getAiSuggestion(),
                    o.getLaborEntries().stream().map(LaborDto::from).toList(),
                    o.getUsedParts().stream().map(UsedPartDto::from).toList());
        }
    }

    @Schema(description = "Данни за нова поръчка")
    public record OrderCreateRequest(
            @NotNull @Schema(example = "1") Long carId,
            @NotNull @PositiveOrZero @Schema(example = "215000") Integer mileage,
            @NotBlank @Size(max = 4000) @Schema(example = "Скърцат предните спирачки") String problemDescription,
            @NotNull @Schema(example = "HIGH") Priority priority,
            @Schema(example = "BRAKES", description = "Ако липсва - GENERAL") Specialization requiredSpecialization,
            @Schema(description = "Ако липсва - според приоритета") LocalDateTime dueDate,
            @Schema(example = "true") Boolean autoAssign) {
    }

    public record StatusChangeRequest(@NotNull OrderStatus status) {
    }

    public record AssignRequest(@NotNull Long mechanicId) {
    }

    public record CarDto(Long id, String licensePlate, String vin, String make, String model, Integer productionYear,
                         String engineType, Integer currentMileage, Long ownerId, String owner) {
        public static CarDto from(Car c) {
            return new CarDto(c.getId(), c.getLicensePlate(), c.getVin(), c.getMake(), c.getModel(), c.getProductionYear(),
                    c.getEngineType(), c.getCurrentMileage(), c.getOwner().getId(), c.getOwner().getFullName());
        }
    }

    public record CustomerDto(Long id, String firstName, String lastName, String phone, String email) {
        public static CustomerDto from(Customer c) {
            return new CustomerDto(c.getId(), c.getFirstName(), c.getLastName(), c.getPhone(), c.getEmail());
        }
    }

    public record PartDto(Long id, String partNumber, String name, String manufacturer, BigDecimal unitPrice,
                          int quantityInStock, int minQuantity, boolean lowStock) {
        public static PartDto from(Part p) {
            return new PartDto(p.getId(), p.getPartNumber(), p.getName(), p.getManufacturer(), p.getUnitPrice(),
                    p.getQuantityInStock(), p.getMinQuantity(), p.isLowStock());
        }
    }

    public record MechanicDto(Long id, String name, Specialization specialization, BigDecimal hourlyRate,
                              boolean available, long activeOrders, int maxActiveOrders, int loadPercent) {
        public static MechanicDto from(MechanicWorkload w) {
            MechanicProfile p = w.profile();
            return new MechanicDto(p.getId(), p.getUser().getFullName(), p.getSpecialization(), p.getHourlyRate(),
                    p.isAvailable(), w.activeOrders(), p.getMaxActiveOrders(), w.loadPercent());
        }
    }

    public record NotificationDto(Long id, NotificationType type, String message, Long orderId, boolean read,
                                  LocalDateTime createdAt) {
        public static NotificationDto from(Notification n) {
            return new NotificationDto(n.getId(), n.getType(), n.getMessage(),
                    n.getOrder() != null ? n.getOrder().getId() : null, n.isRead(), n.getCreatedAt());
        }
    }
}
