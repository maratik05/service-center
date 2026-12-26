package ru.servicecenter.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.servicecenter.model.Client;

public interface ClientRepository extends JpaRepository<Client, Long> {
    boolean existsByFullNameIgnoreCase(String fullName);
}
