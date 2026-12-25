package com.product_service.product__service.service;

import com.product_service.product__service.dto.ProductRequest;
import com.product_service.product__service.dto.ProductResponse;
import com.product_service.product__service.entity.Product;
import com.product_service.product__service.exception.ProductNotFoundException;
import com.product_service.product__service.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import jakarta.persistence.criteria.Predicate;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<ProductResponse> getProducts(String category, String search) {
        String normalizedCategory = normalize(category);
        String normalizedSearch = normalize(search);
        Specification<Product> specification = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.isTrue(root.get("active")));

            if (normalizedCategory != null) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("category")),
                        normalizedCategory.toLowerCase(Locale.ROOT)));
            }

            if (normalizedSearch != null) {
                String searchPattern = "%" + normalizedSearch.toLowerCase(Locale.ROOT) + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), searchPattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), searchPattern)));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };

        return productRepository.findAll(specification, Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long productId) {
        return toResponse(findActiveProduct(productId));
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Product product = new Product();
        applyRequest(product, request);
        product.setActive(true);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long productId, ProductRequest request) {
        Product product = findActiveProduct(productId);
        applyRequest(product, request);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deactivateProduct(Long productId) {
        Product product = findActiveProduct(productId);
        product.setActive(false);
        productRepository.save(product);
    }

    private Product findActiveProduct(Long productId) {
        return productRepository.findByIdAndActiveTrue(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    private void applyRequest(Product product, ProductRequest request) {
        BigDecimal price = request.price();
        product.setName(request.name().trim());
        product.setDescription(request.description().trim());
        product.setPrice(price);
        product.setCategory(request.category().trim());
        product.setImageUrl(request.imageUrl() == null || request.imageUrl().isBlank()
                ? null : request.imageUrl().trim());
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getCategory(),
                product.getImageUrl(),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
