package org.example.repository;

import org.example.entity.InventoryLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryLogRepository extends JpaRepository<InventoryLog, Long> {

    List<InventoryLog> findByProductIdOrderByTimestampDesc(Long productId);

    void deleteByProductId(Long productId);
}
