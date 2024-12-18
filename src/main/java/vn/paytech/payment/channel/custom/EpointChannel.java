/**
 * 
 */
package vn.paytech.payment.channel.custom;

import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.codec.digest.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;

import com.fasterxml.jackson.core.JsonProcessingException;

import vn.paytech.payment.channel.DefaultCoreChannel;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.service.I18nService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.utils.CryptoSecurity;
import vn.paytech.payment.utils.DateUtils;
import vn.paytech.payment.utils.Utils;

/**
 * @author paytechdev
 *
 */
@Component
@Scope("prototype")
public class EpointChannel extends DefaultCoreChannel {

	private static final Logger log = LoggerFactory.getLogger(EpointChannel.class);

	private static final String EPOINT_VITAPAY_PAYLOAD_REWARD_CUSTOMER = "{\"function\":[\"REWARD_CUSTOMERS\"],\"requestId\":\"REQUEST_ID\",\"transaction\":{\"transactionId\":\"TRANSACTION_ID\",\"type\":\"TYPE\",\"issuerId\":\"ISSUER_ID\",\"target\":\"TARGET\",\"quantity\":QUANTITY,\"amount\":AMOUNT,\"fee\":FEE,\"paymentAmount\":PAYMENT_AMOUNT,\"orderId\":\"ORDER_ID\"},\"customer\":{\"customerId\":\"CUSTOMER_ID\"}}";
	private static final String CUSTOMER_OBJ = "{\"customerId\":\"CUSTOMER_ID\"}";
	private static final String TXN_OBJ = "{\"transactionId\":\"TRANSACTION_ID\",\"type\":\"TYPE\",\"issuerId\":\"ISSUER_ID\",\"target\":\"TARGET\",\"quantity\":QUANTITY,\"amount\":AMOUNT,\"fee\":FEE,\"paymentAmount\":PAYMENT_AMNT,\"orderId\":\"ORDER_ID\"}";

	@Autowired
	private I18nService i18n;

	@Value("${epoint.baseUrl}")
	private String baseUrl;

	@Value("${epoint.token}")
	private String token;

	@Value("${epoint_web.baseUrl}")
	private String baseUrlEPointWeb;

	@Value("${epoint_web.clientKey}")
	private String clientKey;

	@Autowired
	private PaymentService paymentService;

	@Retryable(value = { HttpStatusCodeException.class, ResourceAccessException.class }, maxAttempts = 5, backoff = @Backoff(delay = 60000, multiplier = 1))
	@Override
	public void doIpn() throws Exception {
		log.info("[CHANNEL {}] Ipn.", config.getChannel());
		callbackMainApi();
		callbackEpoint();
	}

	@Override
	public void doPushNotify(String errorCode, String errorMessage)
			throws JsonProcessingException, NoSuchAlgorithmException {
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("error_code", errorCode);
		params.put("error_message", errorMessage);

		CryptoSecurity cryptUtils = new CryptoSecurity();
		params.put("checksum", cryptUtils.ComputeSha256Hash(Utils.sortByKeyData(params)));

		String apiEnpoint = String.format(baseUrl, "customerEvnPaymentVitapayPostbackRequest");

		HttpHeaders headers;
		headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		String result = request(HttpMethod.POST, headers, HttpEntity.class, params, String.class, apiEnpoint, true);

	}

	private void callbackMainApi() throws JsonProcessingException {
		/**
		 * postback về mainapi phục vụ reward customer
		 */
		String epointWebEnpoint = String.format(baseUrlEPointWeb);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
//			headers.setContentType(MediaType.APPLICATION_JSON);
		headers.add("clientId", "VITAPAY");

		String traceId = UUID.randomUUID().toString();
		String checksum = DigestUtils.md5Hex(traceId + "VITAPAY" + clientKey).toUpperCase();
		headers.add("checksum", checksum);

		headers.add("requestTime", DateUtils.toNow());
		headers.add("traceId", traceId);

		MultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
		map.add("function", "REWARD_CUSTOMERS");
		map.add("requestId", transaction.getId());

		String customerObj = CUSTOMER_OBJ.replace("CUSTOMER_ID",
				Utils.isNotEmpty(order.getPayerId()) ? order.getPayerId() : "");
		map.add("customer", customerObj);

		log.info("customerObj: " + mapper.writeValueAsString(customerObj));

		Long discount = 0L;
		Long feeThuHo = transaction.getFee() != null ? transaction.getFee() : 0L;
		Long feeProvider = 0L;
		Long paymentAmount = order.getAmount() + feeProvider + feeThuHo - discount;
		String txnObj = TXN_OBJ.replace("REQUEST_ID", Utils.genUuid().replaceAll("-", ""))
				.replace("CUSTOMER_ID", Utils.isNotEmpty(order.getPayerId()) ? order.getPayerId() : "")
				.replace("TRANSACTION_ID", transaction.getId())
				.replace("TYPE", order.getEcollectTxnType() != null ? order.getEcollectTxnType() : "")
				.replace("ISSUER_ID", order.getEcollectTxnIssuer() != null ? order.getEcollectTxnIssuer() : "")
				.replace("AMOUNT", order.getAmount() + "").replace("QUANTITY", "1")
				.replace("TARGET", order.getCustomerId()).replace("FEE", "0")
				.replace("PAYMENT_AMNT", paymentAmount + "").replace("ORDER_ID", order.getId());

		map.add("transaction", txnObj);

//		log.info("request mainapi: " + mapper.writeValueAsString(map));

		String response = request(HttpMethod.POST, headers, HttpEntity.class, map, String.class, epointWebEnpoint, true);

//		log.info("response mainapi: " + response);

		/**
		 * end postback về mainapi phục vụ reward customer
		 */
	}

	private void callbackEpoint() throws JsonProcessingException, NoSuchAlgorithmException {
		// epoint postback
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("pos_access_token", token);
		params.put("merchant_code", order.getProvider().getName());
		params.put("provider_name", order.getProvider().getName());
		params.put("transaction_id", transaction.getId());
		params.put("amount", transaction.getAmount());
		params.put("fee", Optional.ofNullable(transaction.getFee()).orElse(0l));
		params.put("merchant_transaction_id", order.getRefId());
		params.put("telco", order.getMoreInfo());
		params.put("transaction_datetime", new SimpleDateFormat("yyyyMMddhhmmss").format(transaction.getUpdateDate()));

		if (super.payment != null) {
			params.put("bank_account_name", super.payment.getBankAccountName());
			params.put("bank_account_number", super.payment.getBankAccountNumber());
			params.put("card_number", super.payment.getCardNumber());
			params.put("card_brand", super.payment.getCardBrand());
			params.put("card_funding_method", super.payment.getCardFundingMethod());
			params.put("card_scheme", super.payment.getCardScheme());
		}

		if (super.token != null) {
			if (super.token.isResult()) {
				params.put("token", mapper.writeValueAsString(super.token));
				params.put("tokenResult", "SUCCESS");
			} else {
				params.put("tokenResult", "ERROR");
			}
		}

		if (transaction.getStatus().equals(TransactionStatus.APPROVED.name())) {
			params.put("error_code", "000");
			params.put("error_message", i18n.msg("000"));
		} else {
			params.put("error_code", "001");
			params.put("error_message", i18n.msg("007"));
		}
		
		params.put("payment_method", transaction.getMethod());

//		if (transaction.getMethod() == Method.CARD.name()) {
//			params.put("payment_method", "ATM");
//		} else {
//			params.put("payment_method", "MBANKING");
//		}

		params.put("utm_source", order.getPayerId());
		params.put("utm_campaign", order.getCustomerId());
		params.put("utm_content", "");
		params.put("utm_medium", "");

		if (transaction.getMethod().equalsIgnoreCase(Method.CARD.name())) {
			// get payment
			Payment payment = paymentService.findById(transaction.getId());
			String bankCode = transaction.getBankCode();
			if (bankCode.contains("_")) {
				bankCode = bankCode.split("\\_")[1];
			}
			if (Utils.isNotEmpty(payment.getCardNumber())) {
				params.put("bank_code", bankCode.toUpperCase());
				params.put("card_number_enc", DigestUtils.md5Hex(payment.getCardNumber()).toUpperCase());
			}
		}
		CryptoSecurity cryptUtils = new CryptoSecurity();
		params.put("checksum", cryptUtils.ComputeSha256Hash(Utils.sortByKeyData(params)));

//		log.info("request: " + mapper.writeValueAsString(params));
		String path = "customerEvnPaymentVitapayPostbackRequest";
		if (!order.getProviderCode().equalsIgnoreCase("EVN")) {
			path = "customerPartnerPaymentVitapayPostbackRequest";
			params.put("order_id", order.getId());
			params.put("bill_id", order.getBillId());
		} else {
			params.put("order_id", order.getBillId());
		}

		String apiEpoint = String.format(baseUrl, path);

		HttpHeaders headers;
		headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		String result = request(HttpMethod.POST, headers, HttpEntity.class, params, String.class, apiEpoint, true);

//		log.info("response: " + result);

	}

}
