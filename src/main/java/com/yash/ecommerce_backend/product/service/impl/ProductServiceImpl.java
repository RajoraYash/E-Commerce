package com.yash.ecommerce_backend.product.service.impl;
import com.yash.ecommerce_backend.category.entity.Category;
import com.yash.ecommerce_backend.category.repository.CategoryRepository;
import com.yash.ecommerce_backend.product.entity.Product;
import com.yash.ecommerce_backend.product.repository.ProductRepository;
import com.yash.ecommerce_backend.product.service.ProductService;
import com.yash.ecommerce_backend.user.entity.User;
import com.yash.ecommerce_backend.user.enums.Role;
import com.yash.ecommerce_backend.user.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import com.yash.ecommerce_backend.common.exception.ProductNotFoundException;
import com.yash.ecommerce_backend.common.exception.CategoryNotFoundException;
import com.yash.ecommerce_backend.common.exception.DuplicateSkuException;
import java.math.BigDecimal;
import org.springframework.security.access.AccessDeniedException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    public ProductServiceImpl(ProductRepository productRepository
    ,CategoryRepository categoryRepository
    ,UserRepository userRepository){
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Override
    public Product createProduct(Product product) {
       Long categoryId = product.getCategory().getId();
       Category category = categoryRepository.findById(categoryId)
               .orElseThrow(()->new RuntimeException(
                       "Category not found with id " + categoryId)
               );
       product.setCategory(category);
        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        User seller = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        product.setSeller(seller);
       if(productRepository.existsBySku(product.getSku())){
           throw new DuplicateSkuException(
                   "Product already exists with sku " + product.getSku()
           );
       }
       return productRepository.save(product);
    }
    @Override
    public Product getProductById(Long id){
        return productRepository.findById(id)
                .orElseThrow(()-> new ProductNotFoundException("Product not found with id " + id));
    }
    @Override
    public Product updateProduct(Long id , Product product){
        Product existingProduct = productRepository.findById(id)
                .orElseThrow(()-> new ProductNotFoundException(
                        "Product not Found with id " + id
                ));
        verifyProductOwnership(existingProduct);
        Long categoryId = product.getCategory().getId();
        Category category = categoryRepository.findById(categoryId)
                        .orElseThrow(()-> new CategoryNotFoundException(
                                "Category not found with id " + categoryId
                        ));
        existingProduct.setName(product.getName());
        existingProduct.setDescription(product.getDescription());
        existingProduct.setSku(product.getSku());
        existingProduct.setPrice(product.getPrice());
        existingProduct.setCategory(category);
        if(productRepository.existsBySkuAndIdNot(
                product.getSku(),id)){
            throw new DuplicateSkuException(
                    "Sku already used by another product: "
                            +product.getSku()
            );
        }

        return productRepository.save(existingProduct);
    }
    @Override
    public void deleteProduct(Long id){
        Product product  = productRepository.findById(id)
                .orElseThrow(()-> new ProductNotFoundException(
                        "Product not found with id " + id));
        verifyProductOwnership(product);
        productRepository.delete(product);
    }
    private void verifyProductOwnership(Product product) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        User currentUser = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (currentUser.getRole() == Role.ADMIN) {
            return;
        }

        if (!currentUser.getId().equals(product.getSeller().getId())) {
            throw new AccessDeniedException(
                    "You are not allowed to manage this product"
            );
        }
    }
    @Override
    public Page<Product> getAllProducts(Pageable pageable){
        return productRepository.findAll(pageable);
    }
    @Override
    public Page<Product> getProductsByCategory(Long categoryId, Pageable pageable){
        return productRepository.findByCategoryId(categoryId,pageable);
    }
    @Override
    public Page<Product> getProductsByPriceRange(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable
    ){
        return productRepository.findByPriceBetween(minPrice,maxPrice,pageable);
    }
    @Override
    public Page<Product> searchProductsByName(String name, Pageable pageable){
        return productRepository.findByNameContainingIgnoreCase(name,pageable);
    }
}
