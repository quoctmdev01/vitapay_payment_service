package vn.paytech.payment.client;

import java.io.UnsupportedEncodingException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants;
import vn.paytech.payment.common.JConstants.EMoneyConst;
import vn.paytech.payment.entity.QRCodeResource;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.emoney.EmoneyIpnResponse;
import vn.paytech.payment.io.emoney.EmoneyIpnResponseCode;
import vn.paytech.payment.io.emoney.QRCodeEMoneyRequest;
import vn.paytech.payment.io.emoney.QRCodeEMoneyResponse;
import vn.paytech.payment.io.emoney.QRCodeVAIPNRequest;
import vn.paytech.payment.io.emoney.RefundVAResponse;
import vn.paytech.payment.utils.CommonUtils;
import vn.paytech.payment.utils.CryptoSecurity;
import vn.paytech.payment.utils.DateUtils;

@Slf4j
@Component
@Scope("prototype")
public class EMoneyServiceClient extends BaseServiceClient {

	@Value("${emoney.api.prefixQrCode}")
	protected String emoneyPrefixQrcode;

	@Value("${emoney.api.secretKey}")
	protected String emoneySecretKey;

	public EMoneyServiceClient(RestTemplate restTemplate, Environment env, ObjectMapper mapper) {
		super(restTemplate, env, mapper);
	}

	public QRCodeEMoneyResponse requestQRCodeVA(String requestId, String mappingId, Long amount, String issuerId,
			String memo, String fullName, String email, String phoneNumber, String idNo, int qrCodeExpiryTime)
			throws NoSuchAlgorithmException {
		QRCodeEMoneyResponse response = null;
		String responseStr = null;

		try {
			String url = emoneyBaseUrl;

			log.info("qrCodeRequest2EMoney url: " + url);

			HttpHeaders headers = new HttpHeaders();
			headers.add("requestId", requestId);
			headers.add("accountId", emoneyAccountId);
			headers.add("partnerId", emoneyPartnerId);
			String requestTime = DateUtils.toNow();
			headers.add("requestTime", requestTime);

			CryptoSecurity cryptUtils = new CryptoSecurity("QRCodeKey/private-key.pem", null);

			String signature = cryptUtils.GetSignature256(emoneyPartnerId + emoneyAccountId + requestId + requestTime);
			log.info("signature: {}", signature);
			headers.add("signature", signature);

			log.info("headers: {}", headers);

			String beginAt = DateUtils.toNow();
			String endAt = DateUtils.formatDate(DateUtils.addMinutes(qrCodeExpiryTime), JConstants.yyyyMMddHHmmss);
			QRCodeEMoneyRequest qrCodeRequest2EMoney = new QRCodeEMoneyRequest(
					EMoneyConst.FUNCTION_REGISTER_VA_QRCODE.value, mappingId, null,
					EMoneyConst.VA_QRCODE_TYPE_ONCE_LIMIT_TIME.value, amount, issuerId, memo, fullName, email,
					phoneNumber, idNo, beginAt, endAt);

			MultiValueMap<String, String> request = qrCodeRequest2EMoney.convertToMultiValueMap();

			log.info("qrCodeRequest2EMoney: {}", mapper.writeValueAsString(request));

			HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<MultiValueMap<String, String>>(
					request, headers);

			log.info("headers: {}", headers);

			ResponseEntity<QRCodeEMoneyResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST,
					requestEntity, QRCodeEMoneyResponse.class);

			// get response
			response = responseEntity.getBody();

			log.info("QRCodeEMoneyResponse: {}", mapper.writeValueAsString(response));

			return response;
		} catch (HttpClientErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP client error
			log.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP server error
			log.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			// Handle resource access error
			response = null;
			log.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			// Handle message not readable error
			response = null;
			log.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			response = null;
			// Handle error
			log.error(e.getMessage(), e);
		}

		log.info("QRCodeEMoneyResponse: " + responseStr);

		if (responseStr != null) {
			try {
				response = mapper.readValue(responseStr, QRCodeEMoneyResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				log.error(e.getMessage(), e);
			}
		}

		return response;
	}

	public QRCodeEMoneyResponse inquiryQRCodeVA(String requestId, String mappingId) throws NoSuchAlgorithmException {
		QRCodeEMoneyResponse response = null;
		String responseStr = null;

		try {
			String url = emoneyBaseUrl;

			log.info("inquiryQRCodeVA url: " + url);

			HttpHeaders headers = new HttpHeaders();
			headers.add("requestId", requestId);
			headers.add("accountId", emoneyAccountId);
			headers.add("partnerId", emoneyPartnerId);
			String requestTime = DateUtils.toNow();
			headers.add("requestTime", requestTime);

			CryptoSecurity cryptUtils = new CryptoSecurity("QRCodeKey/private-key.pem", null);

			String signature = cryptUtils.GetSignature256(emoneyPartnerId + emoneyAccountId + requestId + requestTime);
			log.info("signature: {}", signature);
			headers.add("signature", signature);

			log.info("headers: {}", headers);

			QRCodeEMoneyRequest qrCodeRequest2EMoney = new QRCodeEMoneyRequest(
					EMoneyConst.FUNCTION_INQUIRY_VA_QRCODE.value, mappingId, null, null, null, null, null, null, null,
					null, null, null, null);

			MultiValueMap<String, String> request = qrCodeRequest2EMoney.convertToMultiValueMap();

			log.info("InquiryQRCodeEMoneyResponse: {}", mapper.writeValueAsString(request));

			HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<MultiValueMap<String, String>>(
					request, headers);

			log.info("headers: {}", headers);

			ResponseEntity<QRCodeEMoneyResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST,
					requestEntity, QRCodeEMoneyResponse.class);

			// get response
			response = responseEntity.getBody();

			log.info("InquiryQRCodeEMoneyResponse: {}", mapper.writeValueAsString(response));

			return response;
		} catch (HttpClientErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP client error
			log.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP server error
			log.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			// Handle resource access error
			response = null;
			log.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			// Handle message not readable error
			response = null;
			log.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			response = null;
			// Handle error
			log.error(e.getMessage(), e);
		}

		log.info("InquiryQRCodeEMoneyResponse: " + responseStr);

		if (responseStr != null) {
			try {
				response = mapper.readValue(responseStr, QRCodeEMoneyResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				log.error(e.getMessage(), e);
			}
		}

		return response;
	}

	public RefundVAResponse requestReverseDeposit(String transactionId, String refundRequestId, long amount,
			String accountId, String note) {
		RefundVAResponse response = null;
		String responseStr = null;

		try {
			String url = emoneyBaseUrl;

			log.info("qrCodeRequest2EMoney url: " + url);

			String requestId = emoneyPrefixQrcode + CommonUtils.getNumericUUID();

			HttpHeaders headers = new HttpHeaders();
			headers.add("requestId", requestId);
			headers.add("accountId", emoneyAccountId);
			headers.add("partnerId", emoneyPartnerId);
			String requestTime = DateUtils.toNow();
			headers.add("requestTime", requestTime);

			CryptoSecurity cryptUtils = new CryptoSecurity("QRCodeKey/private-key.pem", null);

			String signature = cryptUtils.GetSignature256(emoneyPartnerId + emoneyAccountId + requestId + requestTime);
			log.info("signature: {}", signature);
			headers.add("signature", signature);

			log.info("headers: {}", headers);

			MultiValueMap<String, String> request = new LinkedMultiValueMap<>();

			request.add("function", EMoneyConst.FUNCTION_REFUND_VA_QRCODE.value);
			request.add("transactionId", transactionId);
			request.add("requestRevertId", refundRequestId);
			request.add("amount", String.valueOf(amount));
			request.add("reason", accountId != null ? accountId + " " + note : note);

			log.info("refund va request : {}", mapper.writeValueAsString(request));

			HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<MultiValueMap<String, String>>(
					request, headers);

			log.info("headers: {}", headers);

			ResponseEntity<RefundVAResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity,
					RefundVAResponse.class);

			// get response
			response = responseEntity.getBody();

			log.info("QRCodeEMoneyResponse: {}", mapper.writeValueAsString(response));

			return response;
		} catch (HttpClientErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP client error
			log.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP server error
			log.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			// Handle resource access error
			response = null;
			log.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			// Handle message not readable error
			response = null;
			log.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			response = null;
			// Handle error
			log.error(e.getMessage(), e);
		}

		log.info("QRCodeEMoneyResponse: " + responseStr);

		if (responseStr != null) {
			try {
				response = mapper.readValue(responseStr, RefundVAResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				log.error(e.getMessage(), e);
			}
		}

		return response;
	}

	// ---------------------------------V2---------------------------------------

	public QRCodeEMoneyResponse requestQRCodeVA(QRCodeResource resource, int qrCodeExpiryTime)
			throws NoSuchAlgorithmException {
		QRCodeEMoneyResponse response = null;
		String responseStr = null;

		try {
			String url = emoneyBaseUrl;

			log.info("qrCodeRequest2EMoney url: " + url);

			HttpHeaders headers = new HttpHeaders();
			headers.add("requestId", resource.getRequestId());
			headers.add("accountId", emoneyAccountId);
			headers.add("partnerId", emoneyPartnerId);
			String requestTime = DateUtils.toNow();
			headers.add("requestTime", requestTime);

			CryptoSecurity cryptUtils = new CryptoSecurity("QRCodeKey/private-key.pem", null);

			String signature = cryptUtils
					.GetSignature256(emoneyPartnerId + emoneyAccountId + resource.getRequestId() + requestTime);
			log.info("signature: {}", signature);
			headers.add("signature", signature);

			log.info("headers: {}", headers);

			String beginAt = DateUtils.toNow();
			String endAt = DateUtils.formatDate(DateUtils.addMinutes(qrCodeExpiryTime), JConstants.yyyyMMddHHmmss);
			QRCodeEMoneyRequest qrCodeRequest2EMoney = new QRCodeEMoneyRequest(
					EMoneyConst.FUNCTION_REGISTER_VA_QRCODE.value, resource.getPaymentId(), resource.getResourceId(),
					EMoneyConst.VA_QRCODE_TYPE_ONCE_LIMIT_TIME.value, resource.getAmount(), resource.getIssuerId(),
					resource.getMemo(), resource.getFullname(), resource.getEmail(), resource.getPhoneNumber(),
					resource.getIdNo(), beginAt, endAt);

			MultiValueMap<String, String> request = qrCodeRequest2EMoney.convertToMultiValueMap();

			resource.setRequestBody(mapper.writeValueAsString(request));
			log.info("qrCodeRequest2EMoney: {}", resource.getRequestBody());

			HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<MultiValueMap<String, String>>(
					request, headers);

			log.info("headers: {}", headers);

			ResponseEntity<QRCodeEMoneyResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST,
					requestEntity, QRCodeEMoneyResponse.class);

			// get response
			response = responseEntity.getBody();

			resource.setResponseBody(mapper.writeValueAsString(response));
			log.info("QRCodeEMoneyResponse: {}", resource.getResponseBody());

			return response;
		} catch (HttpClientErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP client error
			log.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP server error
			log.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			// Handle resource access error
			response = null;
			log.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			// Handle message not readable error
			response = null;
			log.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			response = null;
			// Handle error
			log.error(e.getMessage(), e);
		}

		log.info("QRCodeEMoneyResponse: " + responseStr);

		if (responseStr != null) {
			resource.setResponseBody(responseStr);
			try {
				response = mapper.readValue(responseStr, QRCodeEMoneyResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				log.error(e.getMessage(), e);
			}
		}

		return response;
	}

	public void verifyChecksumIPN(String requestId, String function, String transactionId, String resourceId,
			String accountNumber, long amount, String receiveTime, String checksum) throws Exception {
		try {
			if (checksum.equals(hash(emoneyPartnerId + emoneyAccountId + requestId + function + transactionId
					+ resourceId + accountNumber + amount + receiveTime + emoneySecretKey))) {
				return;
			}
		} catch (Exception e) {
		}
		log.warn("Checksum không hợp lệ.");
		throw new RestException(CommonCode.REQUEST_INVALID, "Checksum không hợp lệ.");
	}

	public void verifyChecksumIPN(QRCodeVAIPNRequest request, QRCodeResource qrCodeResource) throws Exception {
		try {
			System.out.println("checksum");
			System.out.println(emoneyPartnerId + emoneyAccountId + request.getRequestId()
					+ EMoneyConst.FUNCTION_IPN.value + request.getTransactionId() + qrCodeResource.getResourceId()
					+ request.getAccountNumber() + qrCodeResource.getAmount() + request.getStatus()
					+ request.getReceiveTime() + emoneySecretKey);
			if (request.getChecksum()
					.equals(hash(emoneyPartnerId + emoneyAccountId + request.getRequestId()
							+ EMoneyConst.FUNCTION_IPN.value + request.getTransactionId()
							+ qrCodeResource.getResourceId() + request.getAccountNumber() + qrCodeResource.getAmount()
							+ request.getStatus() + request.getReceiveTime() + emoneySecretKey))) {
				return;
			}
		} catch (Exception e) {
		}
		log.warn("Checksum không hợp lệ.");
		throw new RestException(CommonCode.REQUEST_INVALID, "Checksum không hợp lệ.");
	}

	public String hash(String text) throws NoSuchAlgorithmException, UnsupportedEncodingException {
		MessageDigest md;
		md = MessageDigest.getInstance("MD5");
		byte[] md5hash = new byte[32];
		md.update(text.getBytes("iso-8859-1"), 0, text.length());
		md5hash = md.digest();
		return convertToHex(md5hash);
	}

	private String convertToHex(byte[] data) {
		StringBuffer buf = new StringBuffer();
		for (int i = 0; i < data.length; i++) {
			int halfbyte = (data[i] >>> 4) & 0x0F;
			int two_halfs = 0;
			do {
				if ((0 <= halfbyte) && (halfbyte <= 9))
					buf.append((char) ('0' + halfbyte));
				else
					buf.append((char) ('a' + (halfbyte - 10)));
				halfbyte = data[i] & 0x0F;
			} while (two_halfs++ < 1);
		}
		return buf.toString();
	}

	public EmoneyIpnResponse responseEmoney(String code, String message) {
		switch (code) {

		// TRANSACTION_NOT_FOUND
		case "3001":
			// PAYMENT_NOT_FOUND
		case "2004":
			// NOT_FOUND
		case "003":
			// ORDER_NOT_FOUND
		case "002":
			// ORDER_NOT_FOUND
		case "504":
			// BILL_NOT_FOUND
		case "505":
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.FAI,
					"Thất bại, mã lỗi : " + code + ", message : " + message);
		// PAYMENT_STATUS_INVALID
		case "2013":
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.WOR,
					"Sai trạng thái & điều kiện giao dịch, code : " + code);
		// AMOUNT_INVALID
		case "2012":
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.WOA,
					"Amount invalid : " + code + ", message : " + message);
		// MERCHANT_CODE_INVALID
		case "402":
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.NOF, "Tài khoản định danh không tồn tại : " + code);
		// DUPLICATE_REQUEST
		case "253":
			// DUPLICATE_PAYMENT
		case "254":
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.DUP, "Mã lỗi : " + code + ", message : " + message);
		// Lỗi gạch nợ
		// TRANSACTION_STATUS_INVALID
		case "3004":
			// MerchantCode.MERCHANT_ERROR
		case "404":
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.SUC, EmoneyIpnResponseCode.SUC.name());
		default:
			log.error("Mã lỗi chưa xác định : {} . Response -> BUS", code);
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.BUS, "Lỗi chưa xác định, hãy thử lại sau.");
		}
	}

}
