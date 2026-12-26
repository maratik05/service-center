package ru.servicecenter.web;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.servicecenter.model.OrderStatus;
import ru.servicecenter.service.CsvExportService;
import ru.servicecenter.service.ReportService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;
    private final CsvExportService csvExportService;

    public ReportController(ReportService reportService, CsvExportService csvExportService) {
        this.reportService = reportService;
        this.csvExportService = csvExportService;
    }

    @GetMapping
    public String reports(@RequestParam(required = false) LocalDate from,
                          @RequestParam(required = false) LocalDate to,
                          @RequestParam(required = false) OrderStatus status,
                          Model model) {
        LocalDate effectiveFrom = from != null ? from : LocalDate.now().minusMonths(6).withDayOfMonth(1);
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        addReportAttributes(model, effectiveFrom, effectiveTo, status);
        return "reports";
    }

    @GetMapping("/export/registry.csv")
    public ResponseEntity<byte[]> exportRegistry(@RequestParam(required = false) LocalDate from,
                                                  @RequestParam(required = false) LocalDate to,
                                                  @RequestParam(required = false) OrderStatus status) {
        LocalDate effectiveFrom = from != null ? from : LocalDate.now().minusMonths(6).withDayOfMonth(1);
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        return csvResponse(csvExportService.registry(reportService.registry(effectiveFrom, effectiveTo, status)),
                "otchet-1-reestr-zakazov.csv");
    }

    @GetMapping("/export/categories.csv")
    public ResponseEntity<byte[]> exportCategories(@RequestParam(required = false) LocalDate from,
                                                    @RequestParam(required = false) LocalDate to) {
        LocalDate effectiveFrom = from != null ? from : LocalDate.now().minusMonths(6).withDayOfMonth(1);
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        return csvResponse(csvExportService.categories(reportService.byCategory(effectiveFrom, effectiveTo)),
                "otchet-2-vyruchka-po-kategoriyam.csv");
    }

    @GetMapping("/export/masters.csv")
    public ResponseEntity<byte[]> exportMasters(@RequestParam(required = false) LocalDate from,
                                                 @RequestParam(required = false) LocalDate to) {
        LocalDate effectiveFrom = from != null ? from : LocalDate.now().minusMonths(6).withDayOfMonth(1);
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        return csvResponse(csvExportService.masters(reportService.byMaster(effectiveFrom, effectiveTo)),
                "otchet-3-zagruzka-masterov.csv");
    }

    private void addReportAttributes(Model model, LocalDate from, LocalDate to, OrderStatus status) {
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("status", status);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("registry", reportService.registry(from, to, status));
        model.addAttribute("categories", reportService.byCategory(from, to));
        model.addAttribute("masters", reportService.byMaster(from, to));
    }

    private ResponseEntity<byte[]> csvResponse(byte[] data, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(data);
    }
}
