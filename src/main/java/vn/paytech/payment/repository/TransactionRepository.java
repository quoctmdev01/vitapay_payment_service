package vn.paytech.payment.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateProjection;

@Repository
@Transactional
public interface TransactionRepository extends JpaRepository<Transaction, String> {

	List<Transaction> findByParentId(String parentId);

	@Modifying
	@Query(value = "UPDATE Transaction t SET t.status = :status, t.updateDate = :updateDate WHERE t.id = :id AND t.status != :status")
	int updateTransactionStatus(String id, String status, Date updateDate);

	@Modifying
	@Query(value = "UPDATE Transaction t SET t.status = :status, t.updateDate = :updateDate WHERE t.id = :id AND t.status = :currentStatus")
	int updateTransactionStatus(String id, String status, String currentStatus, Date updateDate);

	@Query(value = "SELECT t FROM Transaction t WHERE (:id IS NULL OR t.id = :id) AND (:parentId IS NULL OR t.parentId = :parentId) AND (:channel IS NULL OR t.channel = :channel) AND (:method IS NULL OR t.method = :method) AND (:type IS NULL OR t.type = :type) AND (:status IS NULL OR t.status = :status)")
	Optional<Transaction> findTransaction(String id, String parentId, String channel, String method, String type,
			String status);
	
	@Query(value = "SELECT t FROM Transaction t WHERE (:id IS NULL OR t.id = :id) AND (:parentId IS NULL OR t.parentId = :parentId) AND (:channel IS NULL OR t.channel = :channel) AND (:method IS NULL OR t.method = :method) AND (:type IS NULL OR t.type = :type) AND (:status IS NULL OR t.status = :status)")
	List<Transaction> findTransactions(String id, String parentId, String channel, String method, String type, String status);

	@Query(value = "SELECT COUNT(t.id) FROM Transaction t WHERE (:parentId IS NULL OR t.parentId = :parentId) AND (:type IS NULL OR t.type = :type) AND (:method IS NULL OR t.method = :method) AND (:status IS NULL OR t.status = :status)")
	int countTransactions(String parentId, String type, String method, String status);

	@Query(value = "SELECT new vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateProjection(t.status, COUNT(t.id)) FROM Transaction t WHERE (:orderId IS NULL OR t.refId = :orderId) AND (:parentId IS NULL OR t.parentId = :parentId) AND (:type IS NULL OR t.type = :type) AND (:method IS NULL OR t.method = :method) AND (:channel IS NULL OR t.channel = :channel) GROUP BY t.status")
	List<TransactionAggregateProjection> findTransactionAggregateProjection(String orderId, String parentId,
			String type, String method, String channel);

	@Query(value = "SELECT t FROM Transaction t WHERE t.parentId IS NULL AND (:status IS NULL OR t.status = :status) AND t.retryableTime <= :retryableTime AND t.reloadCount < :reloadCount")
	List<Transaction> findRetryableTransactions(String status, Date retryableTime, int reloadCount);
	
	@Modifying
	@Query(value = "UPDATE Transaction t SET t.reloadTime = :reloadTime, t.reloadCount = :reloadCount WHERE t.id = :id AND t.reloadCount = :currentCount")
	int updateReload(String id,  Date reloadTime, int reloadCount, int currentCount);
}
