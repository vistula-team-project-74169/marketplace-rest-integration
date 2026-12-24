package com.vistula.marketplace.product;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * CRUD logic for local products. Used by both the REST API and the web interface.
 */
@Service
@Transactional
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Product> findAll(String name) {
        if (StringUtils.hasText(name)) {
            return repository.findByNameContainingIgnoreCaseOrderByIdAsc(name.trim());
        }
        return repository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public Product findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    public Product create(ProductRequest request) {
        Product product = new Product();
        apply(request, product);
        return repository.save(product);
    }

    public Product update(Long id, ProductRequest request) {
        Product product = findById(id);
        apply(request, product);
        return repository.save(product);
    }

    public void delete(Long id) {
        Product product = findById(id);
        repository.delete(product);
    }

    private static void apply(ProductRequest request, Product product) {
        product.setName(request.getName().trim());
        product.setDescription(blankToNull(request.getDescription()));
        product.setCategory(blankToNull(request.getCategory()));
        product.setPrice(request.getPrice());
        product.setCurrency(request.getCurrency().trim().toUpperCase());
        product.setStock(request.getStock());
    }

    private static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
