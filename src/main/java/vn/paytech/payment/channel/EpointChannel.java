/**
 * 
 */
package vn.paytech.payment.channel;

import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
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
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;

import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.utils.CommonUtils;
import vn.paytech.payment.utils.CryptoSecurity;
import vn.paytech.payment.utils.DateUtils;
import vn.paytech.payment.utils.Utils;

/**
 * @author paytechdev
 *
 */
@Component
@Scope("prototype")
public class EpointChannel extends CoreChannel {

	private static final Logger log = LoggerFactory.getLogger(EpointChannel.class);

	private static final String EPOINT_VITAPAY_PAYLOAD_REWARD_CUSTOMER = "{\"function\":[\"REWARD_CUSTOMERS\"],\"requestId\":\"REQUEST_ID\",\"transaction\":{\"transactionId\":\"TRANSACTION_ID\",\"type\":\"TYPE\",\"issuerId\":\"ISSUER_ID\",\"target\":\"TARGET\",\"quantity\":QUANTITY,\"amount\":AMOUNT,\"fee\":FEE,\"paymentAmount\":PAYMENT_AMOUNT,\"orderId\":\"ORDER_ID\"},\"customer\":{\"customerId\":\"CUSTOMER_ID\"}}";
	private static final String CUSTOMER_OBJ = "{\"customerId\":\"CUSTOMER_ID\"}";
	private static final String TXN_OBJ = "{\"transactionId\":\"TRANSACTION_ID\",\"type\":\"TYPE\",\"issuerId\":\"ISSUER_ID\",\"target\":\"TARGET\",\"quantity\":QUANTITY,\"amount\":AMOUNT,\"fee\":FEE,\"paymentAmount\":PAYMENT_AMNT,\"orderId\":\"ORDER_ID\"}";

	@Value("${epoint.baseUrl}")
	private String baseUrl;

	@Value("${epoint.token}")
	private String token;

	@Value("${epoint_web.baseUrl}")
	private String baseUrlEPointWeb;

	@Value("${epoint_web.clientKey}")
	private String clientKey;

	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	PaymentService paymentService;

	@Override
	public void approve() throws JsonProcessingException, NoSuchAlgorithmException {
		log.info("channel epoint approve.");

		callbackMainApi();

		callbackEpoint();
	}
	
	@Override
	public void pushNotify(String errorCode, String errorMessage) throws JsonProcessingException, NoSuchAlgorithmException {
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("pos_access_token", token);
		params.put("merchant_code", order.getServiceProvider());
		params.put("provider_name", order.getServiceProvider());
		params.put("transaction_id", transaction.getId());
		params.put("order_id", order.getBillId());
		params.put("amount", transaction.getAmount());
		params.put("merchant_transaction_id", order.getRefId());
		params.put("telco", order.getMoreInfo());
		params.put("transaction_datetime", new SimpleDateFormat("yyyyMMddhhmmss").format(transaction.getUpdateDate()));
		if(transaction.getStatus().equals(TransactionStatus.APPROVED.name())) {
			params.put("error_code", "000");
			params.put("error_message", i18n.msg("000"));
		}else {
			params.put("error_code", "001");
			params.put("error_message", i18n.msg("007"));
		}
		
		if(transaction.getMethod() == Method.CARD.name()) {
			params.put("payment_method", "ATM");
		}else {
			params.put("payment_method", "MBANKING");
		}
		
		params.put("utm_source", order.getPayerId());
		params.put("utm_campaign", order.getCustomerId());
		params.put("utm_content", "");
		params.put("utm_medium", "");
		
		try {
			if(transaction.getMethod().equalsIgnoreCase(Method.CARD.name()) ) {
				// get payment
//				Payment payment = paymentService.findByOrderId(order.getId());
				Payment payment = paymentService.findById(transaction.getParentId());
				
				String bankCode = transaction.getBankCode();
				if(bankCode.contains("_")) {
					bankCode = bankCode.split("\\_")[1];
				}
				if(Utils.isNotEmpty(payment.getCardNumber())) {
					params.put("bank_code", bankCode.toUpperCase());
					params.put("card_number_enc", DigestUtils
						      .md5Hex(payment.getCardNumber()).toUpperCase());
				}
			}
			
			params.put("checksum", CommonUtils.sha256(Utils.sortByKeyData(params)));
			
			log.info("request: " + mapper.writeValueAsString(params));
			String apiEnpoint = String.format(baseUrl, "customerEvnPaymentVitapayPostbackRequest");
			ResponseEntity<Map> resultData = restTemplate.postForEntity(apiEnpoint, params, Map.class);
			log.info("response: " + mapper.writeValueAsString(resultData.getBody()));
		} catch (Exception e1) {
			log.error(e1.getMessage(), e1);
		}
		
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
				.replace("CUSTOMER_ID", Utils.isNotEmpty(order.getPayerId()) ? order.getPayerId() : "").replace("TRANSACTION_ID", transaction.getId())
				.replace("TYPE", order.getEcollectTxnType() != null ? order.getEcollectTxnType() : "")
				.replace("ISSUER_ID", order.getEcollectTxnIssuer() != null ? order.getEcollectTxnIssuer() : "")
				.replace("AMOUNT", order.getAmount() + "").replace("QUANTITY", "1")
				.replace("TARGET", order.getCustomerId()).replace("FEE", "0")
				.replace("PAYMENT_AMNT", paymentAmount + "").replace("ORDER_ID", order.getId());

		map.add("transaction", txnObj);

//		log.info("request mainapi: " + mapper.writeValueAsString(map));

		HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<MultiValueMap<String, String>>(map, headers);
		String response = request(HttpMethod.POST, headers, HttpEntity.class, request, String.class, epointWebEnpoint, true);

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
		params.put("order_id", order.getBillId());
		params.put("amount", transaction.getAmount());
		params.put("merchant_transaction_id", order.getRefId());
		params.put("telco", order.getMoreInfo());
		params.put("transaction_datetime", new SimpleDateFormat("yyyyMMddhhmmss").format(transaction.getUpdateDate()));
		if (transaction.getStatus().equals(TransactionStatus.APPROVED.name())) {
			params.put("error_code", "000");
			params.put("error_message", i18n.msg("000"));
		} else {
			params.put("error_code", "001");
			params.put("error_message", i18n.msg("007"));
		}

		if (transaction.getMethod() == Method.CARD.name()) {
			params.put("payment_method", "ATM");
		} else {
			params.put("payment_method", "MBANKING");
		}

		params.put("utm_source", order.getPayerId());
		params.put("utm_campaign", order.getCustomerId());
		params.put("utm_content", "");
		params.put("utm_medium", "");

		if (transaction.getMethod().equalsIgnoreCase(Method.CARD.name())) {
			// get payment
			Payment payment = paymentService.findByOrderId(order.getId());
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
		String apiEnpoint = String.format(baseUrl, "customerEvnPaymentVitapayPostbackRequest");
		
		HttpHeaders headers;
		headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		
		String result = request(HttpMethod.POST, headers, HttpEntity.class, params, String.class, apiEnpoint, true);
		
//		log.info("response: " + result);

	}
}
