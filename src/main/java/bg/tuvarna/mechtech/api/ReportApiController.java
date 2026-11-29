package bg.tuvarna.mechtech.api;

import bg.tuvarna.mechtech.service.report.ReportDtos.*;
import bg.tuvarna.mechtech.service.report.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
@Tag(name = "Справки", description = "Справки по произволен период (по подразбиране - последните 30 дни)")
public class ReportApiController {

    private final ReportService reports;

    public ReportApiController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/orders-by-status")
    @Operation(summary = "Брой поръчки по статус, приети в периода")
    public List<StatusCount> ordersByStatus(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.ordersByStatus(Period.of(from, to));
    }

    @GetMapping("/parts")
    @Operation(summary = "Наличности и движение на части за периода")
    public List<PartStockRow> parts(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.stockMovement(Period.of(from, to));
    }

    @GetMapping("/revenue")
    @Operation(summary = "Приходи от приключени поръчки за периода")
    public RevenueSummary revenue(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.revenue(Period.of(from, to));
    }

    @GetMapping("/revenue/daily")
    @Operation(summary = "Приходи по дни")
    public List<DailyRevenue> dailyRevenue(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.dailyRevenue(Period.of(from, to));
    }

    @GetMapping("/mechanics")
    @Operation(summary = "Натовареност на механиците - приключени поръчки, часове и приход от труд")
    public List<MechanicLoad> mechanics(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.mechanicLoad(Period.of(from, to));
    }
}
