package ru.servicecenter.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.servicecenter.model.RepairOrder;

import java.util.List;
import java.util.Optional;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long> {

    @Query("SELECT o FROM RepairOrder o JOIN FETCH o.client ORDER BY o.receivedAt DESC, o.id DESC")
    List<RepairOrder> findAllWithClient();

    @Query("SELECT o FROM RepairOrder o JOIN FETCH o.client WHERE o.id = :id")
    Optional<RepairOrder> findWithClientById(Long id);

    boolean existsByOrderNumber(String orderNumber);
}
