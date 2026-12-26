package ru.servicecenter.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.servicecenter.model.*;
import ru.servicecenter.repository.ClientRepository;
import ru.servicecenter.repository.RepairOrderRepository;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
@RequestMapping("/orders")
public class OrderController {

    private final RepairOrderRepository orderRepository;
    private final ClientRepository clientRepository;

    public OrderController(RepairOrderRepository orderRepository, ClientRepository clientRepository) {
        this.orderRepository = orderRepository;
        this.clientRepository = clientRepository;
    }

    @GetMapping
    public String list(@RequestParam(required = false) OrderStatus status,
                       @ModelAttribute("orderForm") OrderForm orderForm,
                       Model model) {
        model.addAttribute("orders", status == null
                ? orderRepository.findAllWithClient()
                : orderRepository.findAllWithClient().stream().filter(o -> o.getStatus() == status).toList());
        model.addAttribute("clients", clientRepository.findAll());
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("categories", DeviceCategory.values());
        model.addAttribute("selectedStatus", status);
        return "orders";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("orderForm") OrderForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return list(null, form, model);
        }
        RepairOrder order = new RepairOrder();
        order.setOrderNumber(nextOrderNumber());
        order.setClient(clientRepository.findById(form.getClientId()).orElseThrow());
        order.setDevice(form.getDevice().trim());
        order.setCategory(form.getCategory());
        order.setStatus(form.getStatus());
        order.setMaster(form.getMaster().trim());
        order.setDescription(form.getDescription());
        order.setReceivedAt(form.getReceivedAt() == null ? LocalDate.now() : form.getReceivedAt());
        order.setTotalCost(form.getTotalCost());
        if (form.getStatus() == OrderStatus.DELIVERED || form.getStatus() == OrderStatus.CANCELLED) {
            order.setCompletedAt(LocalDate.now());
        }
        orderRepository.save(order);
        redirectAttributes.addFlashAttribute("message", "Заказ " + order.getOrderNumber() + " добавлен");
        return "redirect:/orders";
    }

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id,
                               @RequestParam OrderStatus status,
                               RedirectAttributes redirectAttributes) {
        RepairOrder order = orderRepository.findById(id).orElseThrow();
        order.setStatus(status);
        if ((status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED) && order.getCompletedAt() == null) {
            order.setCompletedAt(LocalDate.now());
        }
        if (status == OrderStatus.IN_PROGRESS || status == OrderStatus.NEW) {
            order.setCompletedAt(null);
        }
        orderRepository.save(order);
        redirectAttributes.addFlashAttribute("message",
                "Статус заказа " + order.getOrderNumber() + " изменён на «" + status.getLabel() + "»");
        return "redirect:/orders";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        RepairOrder order = orderRepository.findById(id).orElseThrow();
        String number = order.getOrderNumber();
        orderRepository.delete(order);
        redirectAttributes.addFlashAttribute("message", "Заказ " + number + " удалён");
        return "redirect:/orders";
    }

    private String nextOrderNumber() {
        int next = 1;
        String candidate;
        do {
            candidate = String.format("SC-%04d", next++);
        } while (orderRepository.existsByOrderNumber(candidate));
        return candidate;
    }

    /** Форма добавления заказа. */
    public static class OrderForm {
        @NotNull(message = "Выберите клиента")
        private Long clientId;

        @NotBlank(message = "Укажите устройство")
        private String device = "";

        @NotNull(message = "Выберите категорию")
        private DeviceCategory category = DeviceCategory.SMARTPHONE;

        @NotNull(message = "Выберите статус")
        private OrderStatus status = OrderStatus.NEW;

        @NotBlank(message = "Укажите мастера")
        private String master = "";

        private String description = "";

        private LocalDate receivedAt = LocalDate.now();

        @NotNull(message = "Укажите стоимость")
        @DecimalMin(value = "0.0", inclusive = false, message = "Стоимость должна быть больше нуля")
        private BigDecimal totalCost = BigDecimal.valueOf(3000);

        public Long getClientId() { return clientId; }
        public void setClientId(Long clientId) { this.clientId = clientId; }
        public String getDevice() { return device; }
        public void setDevice(String device) { this.device = device; }
        public DeviceCategory getCategory() { return category; }
        public void setCategory(DeviceCategory category) { this.category = category; }
        public OrderStatus getStatus() { return status; }
        public void setStatus(OrderStatus status) { this.status = status; }
        public String getMaster() { return master; }
        public void setMaster(String master) { this.master = master; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getReceivedAt() { return receivedAt; }
        public void setReceivedAt(LocalDate receivedAt) { this.receivedAt = receivedAt; }
        public BigDecimal getTotalCost() { return totalCost; }
        public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }
    }
}
