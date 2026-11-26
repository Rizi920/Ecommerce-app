package org.example.service;

import org.example.entity.Inventory;
import org.example.entity.Product;
import org.example.entity.Sale;
import org.example.exception.BusinessRuleException;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.InventoryRepository;
import org.example.repository.SalesRepository;
import org.example.service.impl.SalesServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalesServiceImplTest {

    @Mock
    private SalesRepository salesRepository;
    @Mock
    private InventoryRepository inventoryRepository;

    private SalesServiceImpl service;
    private Inventory inventory;

    @BeforeEach
    void setUp() {
        service = new SalesServiceImpl(salesRepository, inventoryRepository);
        Product product = new Product(1L, "Keyboard", "Electronics", 25.0, LocalDateTime.now());
        inventory = new Inventory(1L, product, 10, LocalDateTime.now());
    }

    @Test
    void createSaleReducesStockAndComputesTotal() {
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));
        when(salesRepository.save(any(Sale.class))).thenAnswer(inv -> inv.getArgument(0));

        Sale sale = service.createSale(1L, 4);

        assertThat(sale.getTotalAmount()).isEqualTo(100.0);
        assertThat(sale.getQuantity()).isEqualTo(4);
        assertThat(inventory.getQuantity()).isEqualTo(6);
        verify(inventoryRepository).save(inventory);
    }

    @Test
    void createSaleRejectsMoreThanAvailableStock() {
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));

        assertThatThrownBy(() -> service.createSale(1L, 11))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Not enough stock");
        verify(salesRepository, never()).save(any());
        assertThat(inventory.getQuantity()).isEqualTo(10);
    }

    @Test
    void createSaleRejectsNonPositiveQuantity() {
        assertThatThrownBy(() -> service.createSale(1L, 0)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void createSaleForUnknownProductIsNotFound() {
        when(inventoryRepository.findByProductId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createSale(99L, 1)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void revenueForCustomRangeSumsSales() {
        Sale a = new Sale(1L, inventory.getProduct(), 1, 25.0, LocalDateTime.now());
        Sale b = new Sale(2L, inventory.getProduct(), 2, 50.0, LocalDateTime.now());
        when(salesRepository.findBySaleDateBetween(any(), any())).thenReturn(List.of(a, b));

        assertThat(service.getRevenueForPeriod(null, "2025-05-01", "2025-05-31")).isEqualTo(75.0);
    }

    @Test
    void revenueRejectsUnknownPeriod() {
        assertThatThrownBy(() -> service.getRevenueForPeriod("hourly", null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void revenueRejectsEndBeforeStart() {
        assertThatThrownBy(() -> service.getRevenueForPeriod(null, "2025-05-10", "2025-05-01"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
