package pharmatrack.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pharmatrack.entity.SalesTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface SalesTransactionRepository extends JpaRepository<SalesTransaction, Integer> {

    List<SalesTransaction> findAllByOrderByTransactionDtDesc();

    List<SalesTransaction> findByUser_UserIdOrderByTransactionDtDesc(Integer userId);

    // Used by the dashboard
    List<SalesTransaction> findByTransactionDtGreaterThanEqual(LocalDateTime from);

    long countByTransactionDtGreaterThanEqual(LocalDateTime from);

    // userId = null means "all employees"
    @Query(value = """
            select t from SalesTransaction t join fetch t.user
            where (:userId is null or t.user.userId = :userId)
              and t.transactionDt >= :from
            order by t.transactionDt desc, t.transactionId desc
            """,
            countQuery = """
            select count(t) from SalesTransaction t
            where (:userId is null or t.user.userId = :userId)
              and t.transactionDt >= :from
            """)
    Page<SalesTransaction> findHistory(@Param("userId") Integer userId,
                                       @Param("from") LocalDateTime from,
                                       Pageable pageable);

    @Query("""
            select sum(t.amount) from SalesTransaction t
            where (:userId is null or t.user.userId = :userId)
              and t.transactionDt >= :from
            """)
    BigDecimal sumAmount(@Param("userId") Integer userId, @Param("from") LocalDateTime from);

    @Query("""
            select sum(i.quantity) from TransactionItem i
            where (:userId is null or i.salesTransaction.user.userId = :userId)
              and i.salesTransaction.transactionDt >= :from
            """)
    Long sumItemsSold(@Param("userId") Integer userId, @Param("from") LocalDateTime from);
}