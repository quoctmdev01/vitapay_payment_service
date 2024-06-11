package vn.paytech.payment.service.facade.payment.zalopay.connect;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Optional;

import javax.annotation.PostConstruct;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.bind.DatatypeConverter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.OutboxEvent;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.io.payment.PaymentAuthorizeResponse;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayEmbedData;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayOrderRequest;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayOrderResponse;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayRefundRequest;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayRefundResponse;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayRetrieveRefundRequest;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayRetrieveRefundResponse;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayRetrieveRequest;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayRetrieveResponse;
import vn.paytech.payment.service.facade.payment.zalopay.connect.util.HMACUtil;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayIpnData;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayIpnRequest;
import vn.paytech.payment.utils.AssertUtil;

@RequiredArgsConstructor
@Component
public class ZaloPayConnect {

	private static final Logger logger = LoggerFactory.getLogger(ZaloPayConnect.class);

	private final RestTemplate restTemplate;
	private final ObjectMapper objectMapper;

	@Value("${zalopay.auth.appId}")
	private int APP_ID;

	@Value("${zalopay.order.create.endpoint}")
	private String CREATE_ORDER_ENDPOINT;

	@Value("${zalopay.order.retrieve.endpoint}")
	private String RETRIEVE_ORDER_ENDPOINT;

	@Value("${zalopay.refund.execute.endpoint}")
	private String REFUND_ENDPOINT;

	@Value("${zalopay.refund.retrieve.endpoint}")
	private String RETRIEVE_REFUND_ENDPOINT;

	@Value("${zalopay.bankcode}")
	private String BANK_CODE;

	@Value("${zalopay.auth.authorizeKey}")
	private String AUTHORIZE_KEY;

	@Value("${zalopay.auth.ipnKey}")
	private String IPN_KEY;

	@Value("${zalopay.ipn}")
	private String CALLBACK_URL;

	@Value("${zalopay.redirectUrl}")
	private String REDIRECT_URL;

	@Value("${zalopay.order.create.expireTime:900}")
	private long EXPIRE_DURATION_SECONDS;

	private Mac ipnHmacSHA256;

	private DateFormat formatter;

	@SneakyThrows
	@PostConstruct
	void init() {
		ipnHmacSHA256 = Mac.getInstance("HmacSHA256");
		ipnHmacSHA256.init(new SecretKeySpec(IPN_KEY.getBytes(), "HmacSHA256"));
		formatter = new SimpleDateFormat("yyMMdd");
	}

	public PaymentAuthorizeResponse authorize(Payment payment, Merchant merchant, OutboxEvent outboxEvent)
			throws Exception {
		String url = CREATE_ORDER_ENDPOINT;
		ZaloPayOrderRequest requestDto = new ZaloPayOrderRequest();

		requestDto.setAppId(APP_ID);
		requestDto.setAppUser(payment.getId());
		requestDto.setAppTransId(payment.getRefId());
		requestDto.setAppTime(new Date().getTime());
		requestDto.setExpireDurationSeconds(EXPIRE_DURATION_SECONDS);
		requestDto.setAmount(payment.getAmount());
		requestDto.setItem(objectMapper.writeValueAsString(new String[] { outboxEvent.getId() }));
		requestDto.setDescription(String.format("%s - Thanh toán đơn hàng %s", payment.getAmount(), payment.getId()));
		requestDto.setEmbedData(objectMapper.writeValueAsString(
				ZaloPayEmbedData.builder().redirectUrl(String.format(REDIRECT_URL, payment.getId())).build()));
		requestDto.setBankCode(BANK_CODE);
		requestDto.setSubAppId(merchant.getZalopaySubAppId());
		requestDto.setMac(getMac(requestDto));
		requestDto.setCallbackUrl(String.format(CALLBACK_URL, payment.getId()));

		preAuthorize(requestDto, payment);

		try {
			logger.info("[ZaloPay Create Order] Request Url  : {}", url);
			logger.info("[ZaloPay Create Order] Request Body : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		HttpEntity<ZaloPayOrderRequest> requestEntity = new HttpEntity<>(requestDto, headers);
		ZaloPayOrderResponse response = null;
		String responseStr = null;

		try {
			ResponseEntity<ZaloPayOrderResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST,
					requestEntity, ZaloPayOrderResponse.class);
			// Get response
			response = responseEntity.getBody();
		} catch (HttpClientErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP client error
			logger.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP server error
			logger.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			// Handle resource access error
			response = null;
			logger.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			// Handle message not readable error
			response = null;
			logger.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			response = null;
			// Handle error
			logger.error(e.getMessage(), e);
		}

		if (responseStr != null) {
			try {
				response = objectMapper.readValue(responseStr, ZaloPayOrderResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		postAuthorize(response, payment);

		try {
			logger.info("[ZaloPay Create Order] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		// @formatter:off - Retrieve Response
		AssertUtil.notNull(response, ProviderCode.PROVIDER_CONNECT_TIMEOUT, "Yêu cầu thanh toán thất bại, vui lòng thử lại sau.");
		switch (Optional.ofNullable(response).map(ZaloPayOrderResponse::getReturnCode).orElse(-1)) {
		case 1:
			break;
		default:
			throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Yêu cầu thanh toán thất bại, vui lòng thử lại sau.");
		}
		// @formatter:on

		PaymentAuthorizeResponse authorizeVO = new PaymentAuthorizeResponse();
		authorizeVO.setId(payment.getId());
		authorizeVO.setBankCode(payment.getBankCode());
		authorizeVO.setAmount(payment.getAmount());
		authorizeVO.setMethod(payment.getMethod());
		authorizeVO.setStatus(payment.getStatus());
		authorizeVO.setRedirectUrl(response.getOrderUrl());

		return authorizeVO;
	}

	public ZaloPayRetrieveResponse retrieve(Payment payment) throws Exception {
		String url = RETRIEVE_ORDER_ENDPOINT;
		ZaloPayRetrieveRequest requestDto = ZaloPayRetrieveRequest.builder().appId(APP_ID)
				.appTransId(payment.getRefId()).build();
		requestDto.setMac(getMac(requestDto));

		preRetrieve(requestDto, payment);

		try {
			logger.info("[ZaloPay Retrieve] Request Url  : {}", url);
			logger.info("[ZaloPay Retrieve] Request Body : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		HttpEntity<ZaloPayRetrieveRequest> requestEntity = new HttpEntity<>(requestDto, headers);
		ZaloPayRetrieveResponse response = null;
		String responseStr = null;

		try {
			ResponseEntity<ZaloPayRetrieveResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST,
					requestEntity, ZaloPayRetrieveResponse.class);
			// Get response
			response = responseEntity.getBody();
		} catch (HttpClientErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP client error
			logger.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP server error
			logger.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			// Handle resource access error
			response = null;
			logger.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			// Handle message not readable error
			response = null;
			logger.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			response = null;
			// Handle error
			logger.error(e.getMessage(), e);
		}

		if (responseStr != null) {
			try {
				response = objectMapper.readValue(responseStr, ZaloPayRetrieveResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		postRetrieve(response, payment);

		try {
			logger.info("[ZaloPay Retrieve] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		// @formatter:off
		AssertUtil.notNull(response, ProviderCode.PROVIDER_CONNECT_TIMEOUT);
		switch (Optional.ofNullable(response).map(ZaloPayRetrieveResponse::getReturnCode).orElse(-1)) {
		case 1:
			AssertUtil.isTrue(response.getAmount() == payment.getAmount(), "[ZaloPay] Số tiền không khớp, vui lòng kiểm tra lại.");
			break;
		case 2:
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT);
		default:
			throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT);
		}
		// @formatter:on
		return response;
	}

	public ZaloPayRefundResponse refund(Payment payment, String id, long amount) throws Exception {
		String url = REFUND_ENDPOINT;
		ZaloPayRefundRequest requestDto = new ZaloPayRefundRequest();

		requestDto.setAppId(APP_ID);
		requestDto.setRefundId(id);
		requestDto.setTransactionId(payment.getParentId());
		requestDto.setAmount(amount);
		requestDto.setTimestamp(new Date().getTime());
		requestDto.setDescription(String.format("Hoan tien giao dich %s Vitapay.", payment.getId()));
		requestDto.setMac(getMac(requestDto));

		preRefund(requestDto, payment);

		try {
			logger.info("[ZaloPay Refund Request] Request Url  : {}", url);
			logger.info("[ZaloPay Refund Request] Request Body : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		HttpEntity<ZaloPayRefundRequest> requestEntity = new HttpEntity<>(requestDto, headers);
		ZaloPayRefundResponse response = null;
		String responseStr = null;

		try {
			ResponseEntity<ZaloPayRefundResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST,
					requestEntity, ZaloPayRefundResponse.class);
			// Get response
			response = responseEntity.getBody();
		} catch (HttpClientErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP client error
			logger.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP server error
			logger.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			// Handle resource access error
			response = null;
			logger.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			// Handle message not readable error
			response = null;
			logger.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			response = null;
			// Handle error
			logger.error(e.getMessage(), e);
		}

		if (responseStr != null) {
			try {
				response = objectMapper.readValue(responseStr, ZaloPayRefundResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		postRefund(response, payment);

		try {
			logger.info("[ZaloPay Refund Request] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		// @formatter:off - Retrieve Response
		AssertUtil.notNull(response, ProviderCode.PROVIDER_CONNECT_TIMEOUT);
		switch (Optional.ofNullable(response).map(ZaloPayRefundResponse::getReturnCode).orElseThrow(() -> new RestException(ProviderCode.PROVIDER_RESPONSE_ERROR))) {
		case 1:
			break;
		case 2:
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, "Giao dịch hoàn thất bại, vui lòng thử lại sau.");
		default:
			throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT, "Giao dịch hoàn đang chờ xử lý, vui lòng kiểm tra lại sau.");
		}
		// @formatter:on

		return response;
	}

	public ZaloPayRetrieveRefundResponse retrieveRefund(String id) throws Exception {
		String url = RETRIEVE_REFUND_ENDPOINT;
		ZaloPayRetrieveRefundRequest requestDto = new ZaloPayRetrieveRefundRequest();

		requestDto.setAppId(APP_ID);
		requestDto.setRefundId(id);
		requestDto.setTimestamp(new Date().getTime());
		requestDto.setMac(getMac(requestDto));

		preRetrieveRefund(requestDto, id);

		try {
			logger.info("[ZaloPay Retrieve Refund] Request Url  : {}", url);
			logger.info("[ZaloPay Retrieve Refund] Request Body : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		HttpEntity<ZaloPayRetrieveRefundRequest> requestEntity = new HttpEntity<>(requestDto, headers);
		ZaloPayRetrieveRefundResponse response = null;
		String responseStr = null;

		try {
			ResponseEntity<ZaloPayRetrieveRefundResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST,
					requestEntity, ZaloPayRetrieveRefundResponse.class);
			// Get response
			response = responseEntity.getBody();
		} catch (HttpClientErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP client error
			logger.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			// Handle HTTP server error
			logger.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			// Handle resource access error
			response = null;
			logger.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			// Handle message not readable error
			response = null;
			logger.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			response = null;
			// Handle error
			logger.error(e.getMessage(), e);
		}

		if (responseStr != null) {
			try {
				response = objectMapper.readValue(responseStr, ZaloPayRetrieveRefundResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		postRetrieveRefund(response, id);

		try {
			logger.info("[ZaloPay Retrieve Refund] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		// @formatter:off - Retrieve Response
		AssertUtil.notNull(response, ProviderCode.PROVIDER_CONNECT_TIMEOUT);
		switch (Optional.ofNullable(response).map(ZaloPayRetrieveRefundResponse::getReturnCode).orElseThrow(() -> new RestException(ProviderCode.PROVIDER_RESPONSE_ERROR))) {
		case 1:
			break;
		case 2:
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, "Hoàn tiền với nhà cung cấp thất bại.");
		default:
			throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT, "Yêu cầu hoàn tiền đang chờ xử lý, vui lòng thử lại sau.");
		}
		// @formatter:on

		return response;
	}

	public boolean verifyIpnRequest(ZaloPayIpnRequest request) {
		try {
			byte[] hashBytes = ipnHmacSHA256.doFinal(request.getData().getBytes());
			String mac = DatatypeConverter.printHexBinary(hashBytes).toLowerCase();
			return request.getMac().equals(mac);
		} catch (Exception e) {
			return false;
		}
	}

	public boolean verifyIpnData(ZaloPayIpnData ipnData, Order order, Payment payment) {
		AssertUtil.isTrue(ipnData.getAmount() == payment.getAmount(),
				"[ZaloPay] Số tiền không khớp, vui lòng kiểm tra lại.");
		return true;
	}

	public String getRefId(Payment payment) {
		return formatter.format(new Date()) + "_" + payment.getId();
	}

	public String generateRefundRequestId(String id) {
		return String.format("%s_%s_%s", formatter.format(new Date()), APP_ID, id);
	}

	protected String getMac(ZaloPayOrderRequest requestDto) {
		// @formatter:off
		return HMACUtil.HMacHexStringEncode(HMACUtil.HMACSHA256, AUTHORIZE_KEY, 
				String.format("%s|%s|%s|%s|%s|%s|%s", 
					requestDto.getAppId(),
					requestDto.getAppTransId(),
					requestDto.getAppUser(),
					requestDto.getAmount(),
					requestDto.getAppTime(),
					requestDto.getEmbedData(),
					requestDto.getItem()
				)
		);
		// @formatter:on
	}

	protected String getMac(ZaloPayRetrieveRequest requestDto) {
		// @formatter:off
		return HMACUtil.HMacHexStringEncode(HMACUtil.HMACSHA256, AUTHORIZE_KEY, 
				String.format("%s|%s|%s", 
						requestDto.getAppId(),
						requestDto.getAppTransId(),
						AUTHORIZE_KEY
					)
				);
		// @formatter:on
	}

	protected String getMac(ZaloPayRefundRequest requestDto) {
		// @formatter:off
		return HMACUtil.HMacHexStringEncode(HMACUtil.HMACSHA256, AUTHORIZE_KEY, 
				String.format("%s|%s|%s|%s|%s", 
						requestDto.getAppId(),
						requestDto.getTransactionId(),
						requestDto.getAmount(),
						requestDto.getDescription(),
						requestDto.getTimestamp()
					)
				);
		// @formatter:on
	}

	protected String getMac(ZaloPayRetrieveRefundRequest requestDto) {
		// @formatter:off
		return HMACUtil.HMacHexStringEncode(HMACUtil.HMACSHA256, AUTHORIZE_KEY, 
				String.format("%s|%s|%s", 
						requestDto.getAppId(),
						requestDto.getRefundId(),
						requestDto.getTimestamp()
						)
				);
		// @formatter:on
	}

	// ------------------ TESTING ------------------
	protected void preAuthorize(ZaloPayOrderRequest requestDto, Payment payment) {

	}

	protected void postAuthorize(ZaloPayOrderResponse response, Payment payment) {

	}

	protected void preRetrieve(ZaloPayRetrieveRequest requestDto, Payment payment) {

	}

	protected void postRetrieve(ZaloPayRetrieveResponse response, Payment payment) {

	}

	protected void preRefund(ZaloPayRefundRequest requestDto, Payment payment) {

	}

	protected void postRefund(ZaloPayRefundResponse response, Payment payment) {

	}

	protected void preRetrieveRefund(ZaloPayRetrieveRefundRequest requestDto, String id) {

	}

	protected void postRetrieveRefund(ZaloPayRetrieveRefundResponse response, String id) {

	}

}
