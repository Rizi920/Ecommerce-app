package org.example.service.impl;

import org.example.entity.Inventory;
import org.example.entity.InventoryLog;
import org.example.entity.Product;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.InventoryLogRepository;
import org.example.repository.InventoryRepository;
import org.example.service.InventoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryLogRepository logRepository;

    public InventoryServiceImpl(InventoryRepository inventoryRepository, InventoryLogRepository logRepository) {
        this.inventoryRepository = inventoryRepository;
        this.logRepository = logRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Inventory> getInventoryByProduct(Product product) {
        return inventoryRepository.findByProduct(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Inventory> getAllInventories() {
        return inventoryRepository.findAll();
    }

    @Override
    public void deleteInventory(Long id) {
        if (!inventoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Inventory not found with id " + id);
        }
        inventoryRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Inventory> getLowStockProducts(int threshold) {
        if (threshold < 0) {
            throw new IllegalArgumentException("threshold must not be negative");
        }
        return inventoryRepository.findByQuantityLessThanEqual(threshold);
    }

    @Override
    public void updateInventory(Long productId, int newQuantity, String updatedBy) {
        if (newQuantity < 0) {
            throw new IllegalArgumentException("quantity must not be negative");
        }
        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for product id " + productId));

        InventoryLog log = new InventoryLog();
        log.setProduct(inventory.getProduct());
        log.setPreviousQuantity(inventory.getQuantity());
        log.setUpdatedQuantity(newQuantity);
        log.setTimestamp(LocalDateTime.now());
        log.setUpdatedBy(updatedBy);
        logRepository.save(log);

        inventory.setQuantity(newQuantity);
        inventory.setLastUpdated(LocalDateTime.now());
        inventoryRepository.save(inventory);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryLog> getHistory(Long productId) {
        return logRepository.findByProductIdOrderByTimestampDesc(productId);
    }
}
