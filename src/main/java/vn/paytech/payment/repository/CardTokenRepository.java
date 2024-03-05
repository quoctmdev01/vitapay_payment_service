package vn.paytech.payment.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.io.projection.CardTokenProjection;

public interface CardTokenRepository extends JpaRepository<CardToken, String> {

	// @formatter:off
	@Query(value = "SELECT c FROM CardToken c WHERE (:id IS NULL OR c.id = :id) AND (:paymentId IS NULL OR c.paymentId = :paymentId) AND (:customerId IS NULL OR c.customerId = :customerId) AND (:channel IS NULL OR c.channel = :channel) AND (:tokenType IS NULL OR c.tokenType = :tokenType) AND (:status IS NULL OR c.status = :status)")
	Optional<CardToken> findCardToken(String id, String paymentId, String customerId, String channel, TokenType tokenType, CardTokenStatus status);
	// @formatter:on

	// @formatter:off
	@Query(value = 
			"SELECT DISTINCT ON (card_number) "
			+ "id, customer_id as \"customerId\", channel, bank_code as \"bankCode\", bank_account_name as \"bankAccountName\", bank_issue as \"bankIssue\", card_number as \"cardNumber\", card_date as \"cardDate\", card_brand as \"cardBrand\", card_funding_method as \"cardFundingMethod\", card_scheme as \"cardScheme\", status, merchant_token as \"merchantToken\", token_type as \"tokenType\", create_date as \"createDate\" "
			+ "from bank_schema.card_token c "
			+ "where c.customer_id = :customerId "
			+ "and (:authorizationId is null OR c.authorization_id = :authorizationId) "
			+ "and channel = :channel "
			+ "and token_type = :tokenType "
			+ "and status = :status "
			+ "order by card_number, update_date desc", nativeQuery = true)
	List<CardTokenProjection> findSavedToken(String customerId, String authorizationId, String channel, String tokenType, String status);
	// @formatter:on

	// @formatter:off
	@Modifying
	@Query(value = "UPDATE CardToken c SET c.status = :status, c.updateDate = :updateDate WHERE c.id = :id AND c.status = :currentStatus")
	int updateCardTokenStatus(String id, CardTokenStatus status, CardTokenStatus currentStatus, Date updateDate);
	// @formatter:on
	
}
