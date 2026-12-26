package ru.servicecenter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.servicecenter.service.ChartService;
import ru.servicecenter.service.ReportService;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ServiceCenterApplicationTests {

    @Autowired
    private ReportService reportService;

    @Autowired
    private ChartService chartService;

    @Test
    void contextLoadsAndDemoDataPresent() {
        assertTrue(reportService.dashboard().totalOrders() > 0);
    }

    @Test
    void reportsAndChartsGenerated() {
        LocalDate from = LocalDate.now().minusMonths(6);
        LocalDate to = LocalDate.now();

        var registry = reportService.registry(from, to, null);
        assertTrue(registry.orderCount() > 0);
        assertEquals(registry.orderCount(), registry.orders().size());

        assertEquals(5, reportService.byCategory(from, to).size());
        assertFalse(reportService.byMaster(from, to).isEmpty());
        assertEquals(6, reportService.byMonth(6).size());

        String bar = chartService.monthlyBarChart(reportService.byMonth(6));
        String donut = chartService.categoryDonutChart(reportService.byCategory(null, null));
        assertTrue(bar.startsWith("<svg") && bar.contains("</svg>"));
        assertTrue(donut.startsWith("<svg") && donut.contains("</svg>"));
    }
}
