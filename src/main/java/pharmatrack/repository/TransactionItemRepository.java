package pharmatrack.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pharmatrack.entity.TransactionItem;

import java.util.List;

public interface TransactionItemRepository extends JpaRepository<TransactionItem, Integer> {

    List<TransactionItem> findBySalesTransaction_TransactionId(Integer transactionId);

}
