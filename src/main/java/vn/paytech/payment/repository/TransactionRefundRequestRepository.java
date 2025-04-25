package vn.paytech.payment.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import vn.paytech.payment.common.JConstants.TransactionRefundStatus;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;

@Repository
public interface TransactionRefundRequestRepository extends JpaRepository<TransactionRefundRequest, String> {

	// @formatter:off
	@Query(value = 
			"SELECT t FROM TransactionRefundRequest t " + 
			"WHERE (:id IS NULL OR t.id = :id) " + 
			"AND (:refId IS NULL OR t.refId = :refId) " + 
			"AND (:channel IS NULL OR t.channel = :channel) " + 
			"AND (:method IS NULL OR t.method = :method) " + 
			"AND (:status IS NULL OR t.status = :status)")
	Optional<TransactionRefundRequest> findTransactionRefundRequest(String id, String refId, String channel, String method, TransactionRefundStatus status);
	// @formatter:on

	@Modifying
	@Query(value = "UPDATE TransactionRefundRequest t SET t.status = :status, t.message = :message, t.reason = :reason, t.reload = :reload, t.updatedTime = :date WHERE t.id = :id AND t.status != :status")
	int updateTransactionRefundRequestStatus(String id, TransactionRefundStatus status, String message, String reason, int reload, Date date);
	
	@Modifying
	@Query(value = "UPDATE TransactionRefundRequest t SET t.status = :status, t.message = :message, t.reason = :reason, t.reload = :reload, t.updatedTime = :date WHERE t.id = :id AND t.status = :currenStatus")
	int updateTransactionRefundRequestStatus(String id, TransactionRefundStatus status, TransactionRefundStatus currenStatus, String message, String reason, int reload, Date date);
	
	@Modifying
	@Query(value = "UPDATE TransactionRefundRequest t SET t.message = :message, t.reason = :reason, t.updatedTime = :date WHERE t.id = :id")
	int updateTransactionRefundRequestStatus(String id, String message, String reason, Date date);

	@Query(value = "SELECT COUNT(t.id) FROM TransactionRefundRequest t WHERE t.transactionId = :transactionId AND t.status NOT IN ('FAILED', 'REJECTED', 'APPROVED', 'REFUSE')")
	int getActiveRefundRequestCount(String transactionId);
	
	@Query(value = "SELECT COALESCE(SUM(t.amount), 0) FROM TransactionRefundRequest t WHERE t.transactionId = :transactionId AND t.status =:status")
	long getRefundAmountByTransactionAndStatus(String transactionId, TransactionRefundStatus status);

	@Query(value = "SELECT t FROM TransactionRefundRequest r JOIN r.refundFeeTransactions t WHERE r.id = :requestId")
	List<Transaction> findRefundFeeTransactions(String requestId);

	@Query(value = "SELECT u.id FROM User u WHERE UPPER(u.userName) = UPPER(:userName)")
	Optional<Long> findMerchantIdByUsername(String userName);
	
	@Query(value = "SELECT t FROM TransactionRefundRequest t WHERE (:status IS NULL OR t.status = :status) AND t.retryableTime <= :retryableTime AND t.reloadCount < :reloadCount")
	List<TransactionRefundRequest> findRetryable(TransactionRefundStatus status, Date retryableTime, int reloadCount);
	
	@Modifying
	@Query(value = "UPDATE TransactionRefundRequest t SET t.reloadTime = :reloadTime, t.reloadCount = :reloadCount WHERE t.id = :id AND t.reloadCount = :currentCount")
	int updateReload(String id,  Date reloadTime, int reloadCount, int currentCount);
	
}
