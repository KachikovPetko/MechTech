package bg.tuvarna.mechtech.api;

import bg.tuvarna.mechtech.api.dto.ApiDtos.*;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.OrderService;
import bg.tuvarna.mechtech.service.dto.OrderFilter;
import bg.tuvarna.mechtech.web.form.OrderForm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Ремонтни поръчки", description = "Създаване, разпределяне и промяна на статуса на поръчки")
public class OrderApiController {

    private final OrderService orderService;
    private final CurrentUserService currentUser;

    public OrderApiController(OrderService orderService, CurrentUserService currentUser) {
        this.orderService = orderService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Търсене на поръчки", description = "Всички филтри са по избор. Периодът е по дата на приемане.")
    public List<OrderDto> search(@RequestParam(required = false) OrderStatus status,
                                 @RequestParam(required = false) Long mechanicId,
                                 @RequestParam(required = false) Long carId,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                 @Parameter(example = "2026-11-01") LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                 @Parameter(example = "2026-11-30") LocalDate to) {
        return orderService.search(new OrderFilter(status, mechanicId, carId, from, to)).stream()
                .map(OrderDto::from).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Детайли за поръчка - с диагностика, труд и вложени части")
    public OrderDetailsDto get(@PathVariable Long id) {
        RepairOrder order = orderService.findDetails(id);
        var user = currentUser.get();
        if (user.getRole() == Role.MECHANIC && !orderService.isAssignedMechanic(order, user)) {
            throw new AccessDeniedException("Поръчката не е твоя");
        }
        return OrderDetailsDto.from(order);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Нова поръчка", description = "По подразбиране се разпределя автоматично към свободен механик.")
    public OrderDto create(@Valid @RequestBody OrderCreateRequest request) {
        OrderForm form = new OrderForm();
        form.setCarId(request.carId());
        form.setMileage(request.mileage());
        form.setProblemDescription(request.problemDescription());
        form.setPriority(request.priority());
        form.setRequiredSpecialization(request.requiredSpecialization() != null
                ? request.requiredSpecialization() : Specialization.GENERAL);
        form.setDueDate(request.dueDate());
        form.setAutoAssign(request.autoAssign() == null || request.autoAssign());
        RepairOrder created = orderService.create(form);
        return OrderDto.from(orderService.findDetails(created.getId()));
    }

    @PostMapping("/{id}/status")
    @Operation(summary = "Смяна на статус", description = "Позволените преходи зависят от ролята на потребителя.")
    public OrderDto changeStatus(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request) {
        orderService.changeStatus(id, request.status());
        return OrderDto.from(orderService.findDetails(id));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Ръчно разпределяне към механик")
    public OrderDto assign(@PathVariable Long id, @Valid @RequestBody AssignRequest request) {
        orderService.assignTo(id, request.mechanicId());
        return OrderDto.from(orderService.findDetails(id));
    }

    @PostMapping("/{id}/auto-assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Автоматично разпределяне според специализацията и натоварването")
    public Map<String, Object> autoAssign(@PathVariable Long id) {
        boolean assigned = orderService.autoAssign(id);
        return Map.of("assigned", assigned, "order", OrderDto.from(orderService.findDetails(id)));
    }
}
