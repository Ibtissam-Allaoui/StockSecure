package fr.stocksecure;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

interface UserRepository extends JpaRepository<AppUser,Long> { Optional<AppUser> findByEmail(String email); }
interface ProductRepository extends JpaRepository<Product,Long> {
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @Query("select p from Product p where p.id = :id") Optional<Product> findLockedById(@Param("id") Long id);
}
interface MovementRepository extends JpaRepository<StockMovement,Long> {
 List<StockMovement> findAllByOrderByCreatedAtDesc();
 boolean existsByProduct_Id(Long productId);
}
