package ru.servicecenter.service;

import org.springframework.stereotype.Service;
import ru.servicecenter.model.DeviceCategory;
import ru.servicecenter.model.OrderStatus;
import ru.servicecenter.model.RepairOrder;
import ru.servicecenter.repository.RepairOrderRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** Формирование трёх отчётов и сводок для дашборда. */
@Service
public class ReportService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMM yy", new Locale("ru"));

    private final RepairOrderRepository orderRepository;

    public ReportService(RepairOrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /** Заказы, попавшие в период и (опционально) имеющие заданный статус. */
    public List<RepairOrder> filter(LocalDate from, LocalDate to, OrderStatus status) {
        return orderRepository.findAllWithClient().stream()
                .filter(o -> from == null || !o.getReceivedAt().isBefore(from))
                .filter(o -> to == null || !o.getReceivedAt().isAfter(to))
                .filter(o -> status == null || o.getStatus() == status)
                .toList();
    }

    public DashboardSummary dashboard() {
        List<RepairOrder> all = orderRepository.findAllWithClient();
        long totalOrders = all.size();
        long openOrders = all.stream().filter(o -> o.getStatus().isOpen()).count();
        BigDecimal revenue = sumRevenue(all);
        BigDecimal averageCheck = totalOrders == 0 ? ZERO : revenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP);
        return new DashboardSummary(totalOrders, openOrders, revenue, averageCheck,
                all.stream().sorted(Comparator.comparing(RepairOrder::getReceivedAt).reversed()).limit(6).toList());
    }

    /** Отчёт 1: реестр заказов за период с итогами. */
    public RegistryReport registry(LocalDate from, LocalDate to, OrderStatus status) {
        List<RepairOrder> orders = filter(from, to, status);
        BigDecimal total = sumRevenue(orders);
        BigDecimal avg = orders.isEmpty() ? ZERO : total.divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP);
        return new RegistryReport(from, to, status, orders, orders.size(), total, avg);
    }

    /** Отчёт 2: выручка по категориям устройств. */
    public List<CategoryRow> byCategory(LocalDate from, LocalDate to) {
        List<RepairOrder> orders = filter(from, to, null);
        BigDecimal totalRevenue = sumRevenue(orders);

        Map<DeviceCategory, List<RepairOrder>> grouped = orders.stream()
                .collect(Collectors.groupingBy(RepairOrder::getCategory));

        List<CategoryRow> rows = new ArrayList<>();
        for (DeviceCategory category : DeviceCategory.values()) {
            List<RepairOrder> list = grouped.getOrDefault(category, List.of());
            BigDecimal revenue = sumRevenue(list);
            BigDecimal share = totalRevenue.compareTo(ZERO) > 0
                    ? revenue.multiply(BigDecimal.valueOf(100)).divide(totalRevenue, 1, RoundingMode.HALF_UP)
                    : ZERO;
            BigDecimal avg = list.isEmpty() ? ZERO
                    : revenue.divide(BigDecimal.valueOf(list.size()), 2, RoundingMode.HALF_UP);
            rows.add(new CategoryRow(category.getLabel(), list.size(), revenue, share, avg));
        }
        rows.sort(Comparator.comparing(CategoryRow::revenue).reversed());
        return rows;
    }

    /** Отчёт 3: загрузка мастеров и средний срок ремонта. */
    public List<MasterRow> byMaster(LocalDate from, LocalDate to) {
        List<RepairOrder> orders = filter(from, to, null);
        Map<String, List<RepairOrder>> grouped = orders.stream()
                .collect(Collectors.groupingBy(o -> o.getMaster() == null || o.getMaster().isBlank()
                        ? "Без мастера" : o.getMaster()));

        List<MasterRow> rows = new ArrayList<>();
        for (Map.Entry<String, List<RepairOrder>> entry : grouped.entrySet()) {
            List<RepairOrder> list = entry.getValue();
            long open = list.stream().filter(o -> o.getStatus().isOpen()).count();
            long completed = list.stream().filter(o -> o.getStatus() == OrderStatus.DELIVERED).count();
            List<Long> durations = list.stream()
                    .filter(o -> o.getCompletedAt() != null && o.getReceivedAt() != null)
                    .map(o -> java.time.temporal.ChronoUnit.DAYS.between(o.getReceivedAt(), o.getCompletedAt()))
                    .filter(d -> d >= 0)
                    .toList();
            double avgDays = durations.isEmpty() ? 0.0
                    : durations.stream().mapToLong(Long::longValue).average().orElse(0.0);
            rows.add(new MasterRow(entry.getKey(), list.size(), open, completed,
                    sumRevenue(list), BigDecimal.valueOf(avgDays).setScale(1, RoundingMode.HALF_UP)));
        }
        rows.sort(Comparator.comparing(MasterRow::revenue).reversed());
        return rows;
    }

    /** Данные для столбчатого графика: выручка по месяцам. */
    public List<MonthRow> byMonth(int lastMonths) {
        List<RepairOrder> all = orderRepository.findAllWithClient();
        YearMonth end = YearMonth.now();
        YearMonth start = end.minusMonths(lastMonths - 1L);

        Map<YearMonth, List<RepairOrder>> grouped = all.stream()
                .filter(o -> o.getStatus().isRevenue()) // только неотменённые
                .collect(Collectors.groupingBy(o -> YearMonth.from(o.getReceivedAt())));

        List<MonthRow> rows = new ArrayList<>();
        for (int i = 0; i < lastMonths; i++) {
            YearMonth month = start.plusMonths(i);
            List<RepairOrder> list = grouped.getOrDefault(month, List.of());
            rows.add(new MonthRow(month.toString(),
                    month.format(MONTH_FORMAT),
                    sumRevenue(list),
                    list.size()));
        }
        return rows;
    }

    private BigDecimal sumRevenue(List<RepairOrder> orders) {
        return orders.stream()
                .filter(o -> o.getStatus().isRevenue())
                .map(o -> o.getTotalCost() == null ? ZERO : o.getTotalCost())
                .reduce(ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public record DashboardSummary(long totalOrders, long openOrders, BigDecimal revenue,
                                   BigDecimal averageCheck, List<RepairOrder> recentOrders) {
    }

    public record RegistryReport(LocalDate from, LocalDate to, OrderStatus status,
                                 List<RepairOrder> orders, long orderCount,
                                 BigDecimal totalRevenue, BigDecimal averageCheck) {
    }

    public record CategoryRow(String category, long orderCount, BigDecimal revenue,
                              BigDecimal sharePercent, BigDecimal averageCheck) {
    }

    public record MasterRow(String master, long totalOrders, long openOrders, long completedOrders,
                            BigDecimal revenue, BigDecimal avgRepairDays) {
    }

    public record MonthRow(String key, String label, BigDecimal revenue, long orderCount) {
    }
}
