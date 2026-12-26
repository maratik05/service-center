package ru.servicecenter.service;

import org.springframework.stereotype.Service;
import ru.servicecenter.model.RepairOrder;
import ru.servicecenter.service.ReportService.*;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Экспорт отчётов в CSV (с BOM для корректного открытия в Excel). */
@Service
public class CsvExportService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public byte[] registry(RegistryReport report) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        appendRow(sb, "Номер", "Дата приёма", "Клиент", "Телефон", "Устройство",
                "Категория", "Статус", "Мастер", "Дата выдачи", "Стоимость, руб");
        for (RepairOrder o : report.orders()) {
            appendRow(sb,
                    o.getOrderNumber(),
                    o.getReceivedAt().format(DATE),
                    o.getClient().getFullName(),
                    o.getClient().getPhone(),
                    o.getDevice(),
                    o.getCategory().getLabel(),
                    o.getStatus().getLabel(),
                    o.getMaster(),
                    o.getCompletedAt() == null ? "" : o.getCompletedAt().format(DATE),
                    o.getTotalCost().toPlainString());
        }
        appendRow(sb, "", "", "", "", "", "", "", "ИТОГО:", report.totalRevenue().toPlainString());
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] categories(List<CategoryRow> rows) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        appendRow(sb, "Категория", "Количество заказов", "Выручка, руб", "Доля, %", "Средний чек, руб");
        for (CategoryRow r : rows) {
            appendRow(sb, r.category(), String.valueOf(r.orderCount()),
                    r.revenue().toPlainString(), r.sharePercent().toPlainString(),
                    r.averageCheck().toPlainString());
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] masters(List<MasterRow> rows) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        appendRow(sb, "Мастер", "Всего заказов", "В работе", "Выдано", "Выручка, руб", "Средний срок, дн");
        for (MasterRow r : rows) {
            appendRow(sb, r.master(), String.valueOf(r.totalOrders()), String.valueOf(r.openOrders()),
                    String.valueOf(r.completedOrders()), r.revenue().toPlainString(),
                    r.avgRepairDays().toPlainString());
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void appendRow(StringBuilder sb, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) sb.append(';');
            String value = cells[i] == null ? "" : cells[i];
            sb.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        sb.append("\r\n");
    }
}
