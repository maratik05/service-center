package ru.servicecenter.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import ru.servicecenter.model.*;
import ru.servicecenter.repository.ClientRepository;
import ru.servicecenter.repository.RepairOrderRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Заполняет БД демонстрационными данными при первом запуске, чтобы отчёты и графики сразу были наполнены. */
@Component
public class DataInitializer implements ApplicationRunner {

    private final ClientRepository clientRepository;
    private final RepairOrderRepository orderRepository;

    public DataInitializer(ClientRepository clientRepository, RepairOrderRepository orderRepository) {
        this.clientRepository = clientRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (clientRepository.count() > 0 || orderRepository.count() > 0) {
            return;
        }

        List<Client> clients = clientRepository.saveAll(List.of(
                new Client("Иванов Алексей Сергеевич", "+7 (999) 123-45-67"),
                new Client("Петрова Мария Игоревна", "+7 (916) 234-56-78"),
                new Client("Смирнов Дмитрий Андреевич", "+7 (903) 345-67-89"),
                new Client("Кузнецова Елена Викторовна", "+7 (925) 456-78-90"),
                new Client("Соколов Павел Николаевич", "+7 (985) 567-89-01"),
                new Client("Новикова Ольга Михайловна", "+7 (926) 678-90-12"),
                new Client("Морозов Артём Олегович", "+7 (915) 789-01-23"),
                new Client("Волкова Анна Дмитриевна", "+7 (977) 890-12-34")
        ));

        String[] masters = {"И. Ковалёв", "С. Мельников", "А. Романов", "Д. Фёдоров"};
        String[][] devices = {
                {"iPhone 13 Pro", "Смартфон", "Замена экрана"},
                {"Samsung Galaxy S23", "Смартфон", "Замена аккумулятора"},
                {"ASUS ZenBook 14", "Ноутбук", "Ремонт материнской платы"},
                {"Lenovo ThinkPad X1", "Ноутбук", "Замена клавиатуры"},
                {"iPad Air 5", "Планшет", "Замена стекла"},
                {"HP ProDesk 400", "Компьютер", "Чистка и замена термопасты"},
                {"Xiaomi 14", "Смартфон", "Ремонт разъёма зарядки"},
                {"MacBook Air M2", "Ноутбук", "Восстановление SSD"},
                {"Huawei MatePad", "Планшет", "Замена дисплея"},
                {"Custom PC (RTX 4060)", "Компьютер", "Замена блока питания"},
                {"Google Pixel 7", "Смартфон", "Замена камеры"},
                {"Acer Aspire 5", "Ноутбук", "Ремонт петли экрана"}
        };
        int[] prices = {8900, 4200, 14500, 6300, 7500, 2800, 3400, 18900, 9800, 5200, 6100, 4700};
        OrderStatus[] statuses = {
                OrderStatus.DELIVERED, OrderStatus.DELIVERED, OrderStatus.DELIVERED,
                OrderStatus.IN_PROGRESS, OrderStatus.NEW, OrderStatus.READY,
                OrderStatus.DELIVERED, OrderStatus.CANCELLED
        };

        LocalDate today = LocalDate.now();
        int seq = 1;
        for (int i = 0; i < 30; i++) {
            // Распределяем заказы примерно за последние 6 месяцев
            int daysAgo = (i * 6) % 175;
            LocalDate received = today.minusDays(daysAgo);
            OrderStatus status = statuses[i % statuses.length];
            String[] dev = devices[i % devices.length];
            LocalDate completed = status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED
                    ? received.plusDays(2 + (i % 6)) : null;
            if (completed != null && completed.isAfter(today)) {
                completed = today;
            }

            RepairOrder order = new RepairOrder();
            order.setOrderNumber(String.format("SC-%04d", seq++));
            order.setClient(clients.get(i % clients.size()));
            order.setDevice(dev[0]);
            order.setCategory(switch (dev[1]) {
                case "Смартфон" -> DeviceCategory.SMARTPHONE;
                case "Ноутбук" -> DeviceCategory.LAPTOP;
                case "Планшет" -> DeviceCategory.TABLET;
                case "Компьютер" -> DeviceCategory.PC;
                default -> DeviceCategory.OTHER;
            });
            order.setStatus(status);
            order.setMaster(masters[i % masters.length]);
            order.setDescription(dev[2]);
            order.setReceivedAt(received);
            order.setCompletedAt(completed);
            order.setTotalCost(BigDecimal.valueOf(prices[i % prices.length] + (i / 12) * 500));
            orderRepository.save(order);
        }
    }
}
