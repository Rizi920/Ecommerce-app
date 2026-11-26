package org.example.service.impl;

import org.example.entity.Inventory;
import org.example.entity.Product;
import org.example.exception.BusinessRuleException;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.InventoryLogRepository;
import org.example.repository.InventoryRepository;
import org.example.repository.ProductRepository;
import org.example.repository.SalesRepository;
import org.example.service.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ProductServiceImpl implements ProductService {

    /** Stock level given to a newly registered product. */
    static final int INITIAL_STOCK = 20;

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryLogRepository inventoryLogRepository;
    private final SalesRepository salesRepository;

    public ProductServiceImpl(ProductRepository productRepository,
                              InventoryRepository inventoryRepository,
                              InventoryLogRepository inventoryLogRepository,
                              SalesRepository salesRepository) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryLogRepository = inventoryLogRepository;
        this.salesRepository = salesRepository;
    }

    @Override
    public Product saveProduct(Product product) {
        validate(product);
        product.setId(null); // never let a client overwrite an existing row through "register"
        product.setCreatedAt(LocalDateTime.now());
        Product savedProduct = productRepository.save(product);

        Inventory inventory = new Inventory();
        inventory.setProduct(savedProduct);
        inventory.setQuantity(INITIAL_STOCK);
        inventory.setLastUpdated(LocalDateTime.now());
        inventoryRepository.save(inventory);

        return savedProduct;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> getProductById(Long id) {
        return productRepository.findById(id);
    }

    @Override
    public Product updateProduct(Long id, Product updatedProduct) {
        validate(updatedProduct);
        return productRepository.findById(id)
                .map(product -> {
                    product.setName(updatedProduct.getName());
                    product.setCategory(updatedProduct.getCategory());
                    product.setPrice(updatedProduct.getPrice());
                    return productRepository.save(product);
                })
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id " + id));
    }

    @Override
    public void deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product not found with id " + id);
        }
        if (salesRepository.existsByProductId(id)) {
            throw new BusinessRuleException("Product " + id + " has recorded sales and cannot be deleted");
        }
        // Inventory and its history reference the product, so remove them first.
        inventoryLogRepository.deleteByProductId(id);
        inventoryRepository.findByProductId(id).ifPresent(inventoryRepository::delete);
        productRepository.deleteById(id);
    }

    private static void validate(Product product) {
        if (product.getName() == null || product.getName().isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        if (product.getPrice() < 0) {
            throw new IllegalArgumentException("price must not be negative");
        }
    }
}
