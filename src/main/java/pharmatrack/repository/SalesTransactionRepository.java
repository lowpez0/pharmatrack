package pharmatrack.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pharmatrack.entity.SalesTransaction;

import java.util.List;

public interface SalesTransactionRepository extends JpaRepository<SalesTransaction, Integer> {

    List<SalesTransaction> findAllByOrderByTransactionDtDesc();

    List<SalesTransaction> findByUser_UserIdOrderByTransactionDtDesc(Integer userId);

}
