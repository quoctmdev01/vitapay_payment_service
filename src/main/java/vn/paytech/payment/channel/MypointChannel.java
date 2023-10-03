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

import vn.paytech.payment.common.JConstants;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.io.vitapay.MyPointProductPaymentRequest;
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
public class MypointChannel extends CoreChannel {

	private static final Logger log = LoggerFactory.getLogger(MypointChannel.class);

	@Value("${mypoint.xBaseUrl:https://api.sandbox.mypoint.com.vn}")
	private String xBaseUrl;
	
	@Value("${mypoint.xApiKey:MJQTINTBMQZDM}")
	private String xApiKey;

	@Value("${mypoint.baseUrl}")
	private String baseUrl;

	@Value("${mypoint.token}")
	private String token;

	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	PaymentService paymentService;

	@Override
	public void approve() throws JsonProcessingException, NoSuchAlgorithmException {
		log.info("channel mypoint approve.");
		callbackMypoint();
	}
	
	@Override
	public void pushNotify(String errorCode, String errorMessage) throws JsonProcessingException, NoSuchAlgorithmException {
		try {
			// build request
			MyPointProductPaymentRequest request = new MyPointProductPaymentRequest(order, token, transaction);
			request.setError_code(errorCode);
			request.setError_message(errorMessage);
			try {
				if (request.getPayment_method().equalsIgnoreCase(JConstants.Method.CARD.name())) {
					// get payment
					Payment payment = paymentService.findById(transaction.getParentId());
					
					if (payment != null) {
						String bankCode = payment.getBankCode();
						if (bankCode.contains("_")) {
							bankCode = bankCode.split("\\_")[1];
						}
						if(Utils.isNotEmpty(payment.getCardNumber())) {
							request.setBank_code(bankCode.toUpperCase());
							request.setCard_number_encrypted(DigestUtils.md5Hex(payment.getCardNumber()).toUpperCase());
						}
					}
				} else {
					request.setBank_code("VITAPAY");
					request.setCard_number_encrypted(DigestUtils.md5Hex(transaction.getFromUserId() + ""));
				}
			} catch (Exception e) {
				log.error(e.getMessage());
			}
			
			
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			if(order.getProviderCode().equalsIgnoreCase("evoucher")) {
				String url = xBaseUrl + "/8854/gup2start/partner/rest/order/api/v1.0/callback";
				headers.add("X-Api-Key", xApiKey);
				
				log.info("Request IPN: {} - Url: {}", "MYPOINT", url);
				log.info("Request IPN: {} - X-Api-Key: {}", "MYPOINT", mapper.writeValueAsString(headers.get("X-Api-Key")));
				log.info("Request IPN: {} - Body: {}", "MYPOINT", mapper.writeValueAsString(request));
				
				HttpEntity<MyPointProductPaymentRequest> requestEntity = new HttpEntity<MyPointProductPaymentRequest>(request, headers);

				ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity, String.class);
				log.info("Response IPN: {} - Body: {}", "MYPOINT", mapper.writeValueAsString(responseEntity.getBody()));
			} else {
				String api = String.format(baseUrl, "customerPartnerPaymentVitapayPostbackRequest");
				log.info("Request IPN: {} - Url: {}", "MYPOINT", api);
				log.info("Request IPN: {} - X-Api-Key: {}", "MYPOINT", mapper.writeValueAsString(headers.get("X-Api-Key")));
				log.info("Request IPN: {} - Body: {}", "MYPOINT", mapper.writeValueAsString(request));
				
				HttpEntity<MyPointProductPaymentRequest> requestEntity = new HttpEntity<MyPointProductPaymentRequest>(request, headers);
				ResponseEntity<String> responseEntity = restTemplate.exchange(api, HttpMethod.POST, requestEntity, String.class);
				log.info("Response IPN: {} - Body: {}", "MYPOINT", mapper.writeValueAsString(responseEntity.getBody()));
			}
		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
	}

	private void callbackMypoint() throws JsonProcessingException, NoSuchAlgorithmException {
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
		String apiEnpoint = String.format(baseUrl, "customerPartnerPaymentVitapayPostbackRequest");
		
		HttpHeaders headers;
		headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		
		String result = request(HttpMethod.POST, headers, HttpEntity.class, params, String.class, apiEnpoint, true);
	}
}
