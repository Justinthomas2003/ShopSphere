package com.shopsphere.repository;
import com.shopsphere.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    Page<Product> findByNameContainingIgnoreCase(String name, Pageable pageable);
    Page<Product> findByActiveTrue(Pageable pageable);
    Optional<Product> findByIdAndActiveTrue(Long id);
    long countByCategoryId(Long categoryId);
    @Query("""
        select p from Product p
        where p.active=true
        and (:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%')))
        and (:categoryId is null or p.category.id=:categoryId)
        and (:brandId is null or p.brand.id=:brandId)
        and (:minPrice is null or p.price>=:minPrice)
        and (:maxPrice is null or p.price<=:maxPrice)
        and (:inStock is null or (:inStock=false) or p.stock>0)
        """)
    Page<Product> search(@Param("keyword") String keyword,@Param("categoryId") Long categoryId,
                         @Param("brandId") Long brandId,@Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice,@Param("inStock") Boolean inStock,
                         Pageable pageable);
}
