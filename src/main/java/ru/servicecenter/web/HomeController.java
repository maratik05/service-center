package ru.servicecenter.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.servicecenter.service.ChartService;
import ru.servicecenter.service.ReportService;

@Controller
public class HomeController {

    private final ReportService reportService;
    private final ChartService chartService;

    public HomeController(ReportService reportService, ChartService chartService) {
        this.reportService = reportService;
        this.chartService = chartService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("summary", reportService.dashboard());
        model.addAttribute("barChart", chartService.monthlyBarChart(reportService.byMonth(6)));
        model.addAttribute("donutChart", chartService.categoryDonutChart(reportService.byCategory(null, null)));
        return "dashboard";
    }
}
