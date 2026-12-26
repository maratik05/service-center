package ru.servicecenter.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.servicecenter.model.Client;
import ru.servicecenter.repository.ClientRepository;
import ru.servicecenter.repository.RepairOrderRepository;

@Controller
@RequestMapping("/clients")
public class ClientController {

    private final ClientRepository clientRepository;
    private final RepairOrderRepository orderRepository;

    public ClientController(ClientRepository clientRepository, RepairOrderRepository orderRepository) {
        this.clientRepository = clientRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping
    public String list(@ModelAttribute("clientForm") ClientForm clientForm, Model model) {
        model.addAttribute("clients", clientRepository.findAll());
        return "clients";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("clientForm") ClientForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return list(form, model);
        }
        Client client = new Client(form.getFullName().trim(), form.getPhone().trim());
        clientRepository.save(client);
        redirectAttributes.addFlashAttribute("message", "Клиент «" + client.getFullName() + "» добавлен");
        return "redirect:/clients";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Client client = clientRepository.findById(id).orElseThrow();
        boolean hasOrders = orderRepository.findAllWithClient().stream()
                .anyMatch(o -> o.getClient().getId().equals(id));
        if (hasOrders) {
            redirectAttributes.addFlashAttribute("error",
                    "Нельзя удалить клиента «" + client.getFullName() + "»: по нему есть заказы");
        } else {
            clientRepository.delete(client);
            redirectAttributes.addFlashAttribute("message", "Клиент «" + client.getFullName() + "» удалён");
        }
        return "redirect:/clients";
    }

    public static class ClientForm {
        @NotBlank(message = "Укажите ФИО клиента")
        private String fullName = "";

        @NotBlank(message = "Укажите телефон")
        private String phone = "";

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
    }
}
