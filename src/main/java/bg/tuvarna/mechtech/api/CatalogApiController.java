package bg.tuvarna.mechtech.api;

import bg.tuvarna.mechtech.api.dto.ApiDtos.*;
import bg.tuvarna.mechtech.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Четене на клиенти, автомобили, части и механици. */
@RestController
@RequestMapping("/api")
@Tag(name = "Номенклатури", description = "Клиенти, автомобили, резервни части и механици")
public class CatalogApiController {

    private final CustomerService customerService;
    private final CarService carService;
    private final OrderService orderService;
    private final InventoryService inventory;
    private final MechanicService mechanicService;

    public CatalogApiController(CustomerService customerService, CarService carService, OrderService orderService,
                                InventoryService inventory, MechanicService mechanicService) {
        this.customerService = customerService;
        this.carService = carService;
        this.orderService = orderService;
        this.inventory = inventory;
        this.mechanicService = mechanicService;
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Клиенти (търсене по име или телефон)")
    public List<CustomerDto> customers(@RequestParam(required = false) String q) {
        return customerService.search(q).stream().map(CustomerDto::from).toList();
    }

    @GetMapping("/cars")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Автомобили (търсене по номер, марка, модел, VIN)")
    public List<CarDto> cars(@RequestParam(required = false) String q) {
        return carService.search(q).stream().map(CarDto::from).toList();
    }

    @GetMapping("/cars/{id}/history")
    @Operation(summary = "История на ремонтите за автомобил")
    public List<OrderDto> carHistory(@PathVariable Long id) {
        carService.findById(id);
        return orderService.historyForCar(id).stream().map(OrderDto::from).toList();
    }

    @GetMapping("/parts")
    @Operation(summary = "Резервни части и наличности")
    public List<PartDto> parts(@RequestParam(required = false) String q,
                               @RequestParam(defaultValue = "false") boolean lowOnly) {
        var parts = lowOnly ? inventory.lowStockParts() : inventory.searchParts(q);
        return parts.stream().map(PartDto::from).toList();
    }

    @GetMapping("/mechanics")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Механици със специализация и текущо натоварване")
    public List<MechanicDto> mechanics() {
        return mechanicService.findAllWithWorkload().stream().map(MechanicDto::from).toList();
    }
}
