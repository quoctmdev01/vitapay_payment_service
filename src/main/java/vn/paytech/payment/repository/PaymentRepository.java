package vn.paytech.payment.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.schedule.risk.napas.io.FraudPaymentProjection;
import vn.paytech.payment.schedule.risk.napas.io.NapasRiskCardProjection;
import vn.paytech.payment.schedule.risk.napas.io.NapasRiskUserProjection;

@Repository
@Transactional
public interface PaymentRepository extends JpaRepository<Payment, String> {

	Optional<Payment> findByOrderId(String id);

	@Modifying
	@Query(value = "UPDATE Payment p SET p.status = :status, p.updateDate = :updateDate WHERE p.id = :id AND p.status != :status")
	int updatePaymentStatus(String id, String status, Date updateDate);

	@Modifying
	@Query(value = "UPDATE Payment p SET p.status = :status, p.updateDate = :updateDate WHERE p.id = :id AND p.status = :currentStatus")
	int updatePaymentStatus(String id, String status, String currentStatus, Date updateDate);

	// @formatter:off
	@Query(value = "SELECT COUNT(p.id) FROM Payment p WHERE (:refId IS NULL OR p.refId = :refId) AND (:orderId IS NULL OR p.orderId = :orderId) AND (:status IS NULL OR p.status = :status)")
	int countPaymentByRefIdAndOrderId(String refId, String orderId, String status);
	// @formatter:on
	
	// @formatter:off
	@Query(value = 
			"select " + 
			"p.bank_account_name as name, p.card_number as number, count(distinct(p.payer_id)) as count " + 
			"from bank_schema.payment p  " + 
			"where p.method = 'CARD' " + 
			"AND p.type = 'PAYMENT' " + 
			"and p.status = 'APPROVED' " + 
			"and p.create_date >= :fromDate " + 
			"and p.card_number is not null " + 
			"and p.amount >= :amount " + 
			"group by p.bank_account_name, p.card_number " + 
			"having count(distinct(p.payer_id)) >= :count " + 
			"order by count desc", nativeQuery = true)
	List<NapasRiskCardProjection> findNapasRiskCards(int count, long amount, Date fromDate);
	// @formatter:on

	// @formatter:off
	@Query(value = 
			"select  " + 
			"p.payer_id as id, c.channel as channel, count(distinct(p.bank_account_name, p.card_number)) as count " + 
			"from bank_schema.payment p " + 
			"join bank_schema.card_token c on p.authorization_id = c.id " + 
			"where p.\"method\" = 'CARD' " + 
			"and p.type = 'PAYMENT' " + 
			"and p.status = 'APPROVED' " + 
			"and c.channel in ('MYPOINT', 'EPOINT') " + 
			"and p.create_date >= :fromDate " + 
			"and p.amount >= :amount " + 
			"group by p.payer_id, c.channel " + 
			"having count(distinct(p.bank_account_name, p.card_number)) >= :count " + 
			"order by count desc", nativeQuery = true)
	List<NapasRiskUserProjection> findNapasRiskUsers(int count, long amount, Date fromDate);
	// @formatter:on
	
	// @formatter:off
	@Query(value = 
			  "select p.id as id, p.order_id as \"orderId\", p.payer_id as \"payerId\", c.channel as channel, p.amount as amount, p.card_number as \"cardNumber\", p.bank_account_name as \"cardName\", p.update_date as \"updateDate\" " + 
			  "from bank_schema.payment p  " + 
			  "join bank_schema.card_token c on p.authorization_id = c.id " + 
			  "where " + 
			  "p.status = 'APPROVED' " + 
			  "and p.type = 'PAYMENT' " + 
			  "and p.method = 'CARD' " + 
			  "and p.card_number = :cardNumber " + 
			  "and p.bank_account_name = :bankAccountName " + 
			  "and p.update_date >= :fromDate", nativeQuery = true)
	List<FraudPaymentProjection> findFraudPayments(String cardNumber, String bankAccountName, Date fromDate);
	// @formatter:on
	
	// @formatter:off
	@Query(value = 
			"select p.id as id, p.order_id as \"orderId\", p.payer_id as \"payerId\", c.channel as channel, p.amount as amount, p.card_number as \"cardNumber\", p.bank_account_name as \"cardName\", p.update_date as \"updateDate\" " + 
			"from bank_schema.payment p  " + 
			"join bank_schema.card_token c on p.authorization_id = c.id " + 
			"where p.payer_id = :payerId " +
			"and c.channel = :channel " + 
			"and p.status = 'APPROVED' " + 
			"and p.type = 'PAYMENT' " + 
			"and p.method = 'CARD' " + 
			"and p.update_date >= :fromDate", nativeQuery = true)
	List<FraudPaymentProjection> findFraudUserPayments(String payerId, String channel, Date fromDate);
	// @formatter:on
	
	// @formatter:off
	@Query(value = 
			"select p.id as id, p.method as method, p.order_id as \"orderId\", p.payer_id as \"payerId\", c.channel as channel, p.amount as amount, p.card_number as \"cardNumber\", p.bank_account_name as \"cardName\", p.update_date as \"updateDate\" " + 
					"from bank_schema.payment p  " + 
					"join bank_schema.card_token c on p.authorization_id = c.id " + 
					"where p.amount >= :minAmount " +
					"and c.channel IN :channels " + 
					"and p.status = 'APPROVED' " + 
					"and p.type = 'PAYMENT' " + 
					"and p.update_date >= :fromDate", nativeQuery = true)
	List<FraudPaymentProjection> findFraudAmountPayments(long minAmount, List<String> channels, Date fromDate);
	// @formatter:on
	
}
