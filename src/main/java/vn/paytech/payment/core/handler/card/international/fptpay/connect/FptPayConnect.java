package vn.paytech.payment.core.handler.card.international.fptpay.connect;

import java.util.Base64;
import java.util.Optional;

import javax.annotation.PostConstruct;

import org.apache.commons.codec.digest.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.vavr.control.Try;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayCard;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayCustomer;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayDevice;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayMethod;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayOrder;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayPayment;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayResult;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayToken;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayTxn;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.mixin.FptPayCardMixIn;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.mixin.FptPayTokenMixIn;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.mixin.FtpPayRequestParamMixIn;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.request.FptPayRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.request.FtpPayRequestParam;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.response.FptPayResponse;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.ipn.FptPayIpnRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.ipn.FptPayRefundIpnRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayGetAccessTokenRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayGetAccessTokenResponse;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRefundParam;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRefundRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRefundResponse;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRetrieveRefundParam;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRetrieveRefundRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRetrieveRefundResponse;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.retrieve.FptPayRetrieveRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.retrieve.FptPayRetrieveResponse;
import vn.paytech.payment.core.payment_method.Card;
import vn.paytech.payment.core.payment_method.mixin.CardMixIn;
import vn.paytech.payment.exception.RestException;

@Component
@RequiredArgsConstructor
public class FptPayConnect {

	private static final Logger logger = LoggerFactory.getLogger(FptPayConnect.class);

	protected final RestTemplate restTemplate;
	protected final ObjectMapper mapper;

	@Value("${fptpay.api.init_session.endpoint}")
	protected String INIT_SESSION_ENDPOINT;

	@Value("${fptpay.api.retrieve.endpoint}")
	protected String RETRIEVE_ENDPOINT;

	@Value("${fptpay.api.refund.attempt.endpoint}")
	protected String REFUND_ENDPOINT;

	@Value("${fptpay.api.refund.retrieve.endpoint}")
	protected String RETRIEVE_REFUND_ENDPOINT;

	@Value("${fptpay.api.auth.endpoint}")
	protected String GET_ACCESS_TOKEN_ENDPOINT;

	@Value("${fptpay.config.token_transaction_type:MIT}")
	protected String TOKEN_TRANSACTION_TYPE;

	@Value("${fptpay.config.currency:VND}")
	protected String CURRENCY;

	@Value("${fptpay.auth.merchant_id}")
	protected String MERCHANT_ID;

	@Value("${fptpay.auth.terminal_id}")
	protected String TERMINAL_ID;

	@Value("${fptpay.auth.secret_key}")
	protected String SECRET_KEY;

	@Value("${fptpay.auth.client_id}")
	protected String CLIENT_ID;

	@Value("${fptpay.auth.client_secret}")
	protected String CLIENT_SECRET;

	@Value("${fptpay.config.return_url}")
	protected String RETURN_URL;

	@Value("${fptpay.config.cancel_url}")
	protected String CANCEL_URL;

	protected ObjectMapper loggingMapper;

	@PostConstruct
	void init() {
		loggingMapper = new ObjectMapper();
		loggingMapper.addMixIn(Card.class, CardMixIn.class);
		loggingMapper.addMixIn(FtpPayRequestParam.class, FtpPayRequestParamMixIn.class);
		loggingMapper.addMixIn(FptPayCard.class, FptPayCardMixIn.class);
		loggingMapper.addMixIn(FptPayToken.class, FptPayTokenMixIn.class);
		loggingMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
	}

	@SneakyThrows
	public FptPayResponse init(FtpPayRequestParam param) {
		// @formatter:off
		logger.info("[FPT PAY] Init Payment Request Params : {}", toJsonStr(param));
		String url = INIT_SESSION_ENDPOINT;
		HttpHeaders headers = new HttpHeaders();
		FptPayRequest requestDto = FptPayRequest.builder()
			.merchantId(MERCHANT_ID)
			.terminalId(TERMINAL_ID)
			.method(FptPayMethod.builder().value("INTERNATIONAL").option(0).build())
			.order(
				FptPayOrder.builder()
					.id(param.getId())
					.amount(String.valueOf(param.getAmount()))
					.currency(CURRENCY)
					.build())
			.card(
				Optional.ofNullable(param.getCard())
					.map(card -> 
						FptPayCard.builder()
							.number(param.getCard().getNumber())
							.month(param.getCard().getMonth())
							.year(param.getCard().getYear())
							.cvv(param.getCard().getCvc())
							.build())
					.orElse(null))
			.token(
				Optional.ofNullable(param.getToken())
					.filter(StringUtils::hasText)
					.map(token -> 
						FptPayToken.builder()
							.value(token)
							.transactionType(param.isAutoPay() ? "MIT" : "CIT")
							.build())
					.orElse(null))
			.returnToken(param.isReturnToken())
			.returnUrl(RETURN_URL)
			.cancelUrl(CANCEL_URL)
			.build();
		requestDto.setSignature(generateSignature(requestDto));
		
		logger.info("[FPT PAY] Init Payment Request Url    : {}", url);
		logger.info("[FPT PAY] Init Payment Request Body   : {}", toJsonStr(requestDto));

		FptPayResponse response = null;
		String responseStr = null;

		try {
			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(requestDto, headers), String.class);
			responseStr = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			logger.error(e.getMessage(), e);
			responseStr = e.getResponseBodyAsString();
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		
		if(StringUtils.hasText(responseStr)) {
			try {
				response = mapper.readValue(responseStr, FptPayResponse.class);
			} catch (Exception e) {
				logger.warn(e.getMessage(), e);
			}
		}

		logger.info("[FPT PAY] Init Payment Response Body   : {}", toJsonStr(response));
		
		if(response == null) {
			throw new RestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT);
		}
		
		return response;
		// @formatter:on
	}

	@SneakyThrows
	public FptPayRetrieveResponse retrieve(String id) {
		// @formatter:off
		String url = RETRIEVE_ENDPOINT;
		HttpHeaders headers = new HttpHeaders();
		FptPayRetrieveRequest requestDto = FptPayRetrieveRequest.builder()
			.merchantId(MERCHANT_ID)
			.terminalId(TERMINAL_ID)
			.orderId(id)
			.build();
		requestDto.setSignature(generateSignature(requestDto));
		
		logger.info("[FPT PAY] Retrieve Payment Request Url    : {}", url);
		logger.info("[FPT PAY] Retrieve Payment Request Body   : {}", toJsonStr(requestDto));

		FptPayRetrieveResponse response = null;
		String responseStr = null;

		try {
			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(requestDto, headers), String.class);
			responseStr = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			logger.error(e.getMessage(), e);
			responseStr = e.getResponseBodyAsString();
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		
		if(StringUtils.hasText(responseStr)) {
			try {
				response = mapper.readValue(responseStr, FptPayRetrieveResponse.class);
			} catch (Exception e) {
				logger.warn(e.getMessage(), e);
			}
		}

		if(response == null) {
			throw new RestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT);
		}
		
		logger.info("[FPT PAY] Retrieve Payment Response Body   : {}", toJsonStr(response));
		
		return response;
		// @formatter:on
	}

	public FptPayRefundResponse refund(FptPayRefundParam param) {
		// @formatter:off
		String url = REFUND_ENDPOINT;
		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(getAccessToken());
		FptPayRefundRequest requestDto = FptPayRefundRequest.builder()
			.merchantId(MERCHANT_ID)
			.terminalId(TERMINAL_ID)
			.orderId(param.getPaymentId())
			.traceId(param.getId())
			.refundAmount(param.getAmount())
			.currency(CURRENCY)
			.refundType(param.isTotal() ? 2 : 1)
			.description(param.getDescription())
			.build();
		requestDto.setSignature(generateSignature(requestDto));
		
		logger.info("[FPT PAY] Refund Payment Request Url    : {}", url);
		logger.info("[FPT PAY] Refund Payment Request Body   : {}", toJsonStr(requestDto));

		FptPayRefundResponse response = null;
		String responseStr = null;

		try {
			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(requestDto, headers), String.class);
			responseStr = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			logger.error(e.getMessage(), e);
			responseStr = e.getResponseBodyAsString();
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		
		if(StringUtils.hasText(responseStr)) {
			try {
				response = mapper.readValue(responseStr, FptPayRefundResponse.class);
			} catch (Exception e) {
				logger.warn(e.getMessage(), e);
			}
		}

		if(response == null) {
			throw new RestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT);
		}
		
		logger.info("[FPT PAY] Refund Payment Response Body   : {}", toJsonStr(response));
		
		return response;
		// @formatter:on
	}

	public FptPayRetrieveRefundResponse retrieveRefund(FptPayRetrieveRefundParam param) {
		// @formatter:off
		String url = RETRIEVE_REFUND_ENDPOINT;
		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(getAccessToken());
		FptPayRetrieveRefundRequest requestDto = FptPayRetrieveRefundRequest.builder()
				.merchantId(MERCHANT_ID)
				.terminalId(TERMINAL_ID)
				.orderId(param.getPaymentId())
				.traceId(param.getId())
//				.refundId(param.getRefundId())
				.build();
		requestDto.setSignature(generateSignature(requestDto));
		
		logger.info("[FPT PAY] Retrieve Refund Request Url    : {}", url);
		logger.info("[FPT PAY] Retrieve Refund Request Body   : {}", toJsonStr(requestDto));
		
		FptPayRetrieveRefundResponse response = null;
		String responseStr = null;
		
		try {
			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(requestDto, headers), String.class);
			responseStr = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			logger.error(e.getMessage(), e);
			responseStr = e.getResponseBodyAsString();
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		
		if(StringUtils.hasText(responseStr)) {
			try {
				response = mapper.readValue(responseStr, FptPayRetrieveRefundResponse.class);
			} catch (Exception e) {
				logger.warn(e.getMessage(), e);
			}
		}
		
		if(response == null) {
			throw new RestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT);
		}
		
		logger.info("[FPT PAY] Retrieve Refund Response Body   : {}", toJsonStr(response));
		
		return response;
		// @formatter:on
	}

	protected String getAccessToken() {
		// @formatter:off
		String url = GET_ACCESS_TOKEN_ENDPOINT;
		HttpHeaders headers = new HttpHeaders();
		headers.set("Authorization", "Basic " + Base64.getEncoder().encodeToString(String.format("%s:%s", CLIENT_ID, CLIENT_SECRET).getBytes()));
		FptPayGetAccessTokenRequest requestDto = FptPayGetAccessTokenRequest.builder()
			.grantType("client_credentials")
			.build();
		
		logger.info("[FPT PAY] Get Token Request Url    : {}", url);
		logger.info("[FPT PAY] Get Token Request Body   : {}", toJsonStr(requestDto));

		FptPayGetAccessTokenResponse response = null;
		String responseStr = null;

		try {
			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(requestDto, headers), String.class);
			responseStr = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			logger.error(e.getMessage(), e);
			responseStr = e.getResponseBodyAsString();
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		
		if(StringUtils.hasText(responseStr)) {
			try {
				response = mapper.readValue(responseStr, FptPayGetAccessTokenResponse.class);
			} catch (Exception e) {
				logger.warn(e.getMessage(), e);
			}
		}

		if(response == null) {
			throw new RestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT);
		}
		
		logger.info("[FPT PAY] Get Token Response Body   : {}", toJsonStr(response));
		
		return response.getAccess_token();
		// @formatter:on
	}

	protected String generateSignature(FptPayRequest request) {
		StringBuilder sb = new StringBuilder();
		sb.append(Optional.ofNullable(request.getMerchantId()).orElse(""));
		sb.append(Optional.ofNullable(request.getTerminalId()).orElse(""));
		sb.append(Optional.ofNullable(request.getMethod()).map(FptPayMethod::getValue).orElse(""));
		sb.append(
				Optional.ofNullable(request.getMethod()).map(FptPayMethod::getOption).map(String::valueOf).orElse(""));
		sb.append(Optional.ofNullable(request.getOrder()).map(FptPayOrder::getId).orElse(""));
		sb.append(Optional.ofNullable(request.getOrder()).map(FptPayOrder::getAmount).orElse(""));
		sb.append(Optional.ofNullable(request.getOrder()).map(FptPayOrder::getCurrency).orElse(""));
		sb.append(Optional.ofNullable(request.getOrder()).map(FptPayOrder::getDescription).orElse(""));
		sb.append(Optional.ofNullable(request.getCard()).map(FptPayCard::getNumber).orElse(""));
		sb.append(Optional.ofNullable(request.getCard()).map(FptPayCard::getHolderName).orElse(""));
		sb.append(Optional.ofNullable(request.getCard()).map(FptPayCard::getMonth).orElse(""));
		sb.append(Optional.ofNullable(request.getCard()).map(FptPayCard::getYear).orElse(""));
		sb.append(Optional.ofNullable(request.getCard()).map(FptPayCard::getCvv).orElse(""));
		sb.append(Optional.ofNullable(request.isReturnToken()).map(String::valueOf).orElse(""));
		sb.append(Optional.ofNullable(request.getToken()).map(FptPayToken::getValue).orElse(""));
		sb.append(Optional.ofNullable(request.getToken()).map(FptPayToken::getTransactionType).orElse(""));
		sb.append(Optional.ofNullable(request.getCustomer()).map(FptPayCustomer::getFirstName).orElse(""));
		sb.append(Optional.ofNullable(request.getCustomer()).map(FptPayCustomer::getLastName).orElse(""));
		sb.append(Optional.ofNullable(request.getCustomer()).map(FptPayCustomer::getPhoneNumber).orElse(""));
		sb.append(Optional.ofNullable(request.getDevice()).map(FptPayDevice::getOs).orElse(""));
		sb.append(Optional.ofNullable(request.getDevice()).map(FptPayDevice::getApp).orElse(""));
		sb.append(Optional.ofNullable(request.getDevice()).map(FptPayDevice::getId).orElse(""));
		sb.append(Optional.ofNullable(request.getReturnUrl()).orElse(""));
		sb.append(Optional.ofNullable(request.getCancelUrl()).orElse(""));
		sb.append(SECRET_KEY);
		return DigestUtils.sha256Hex(sb.toString());
	}

	protected String generateSignature(FptPayRetrieveRequest request) {
		StringBuilder sb = new StringBuilder();
		sb.append(Optional.ofNullable(request.getMerchantId()).orElse(""));
		sb.append(Optional.ofNullable(request.getTerminalId()).orElse(""));
		sb.append(Optional.ofNullable(request.getOrderId()).orElse(""));
		sb.append(SECRET_KEY);
		return DigestUtils.sha256Hex(sb.toString());
	}

	protected String generateSignature(FptPayRefundRequest request) {
		String data = String.join("|", request.getMerchantId(), request.getTerminalId(), request.getOrderId(), request.getTraceId(),
				String.valueOf(request.getRefundAmount()), String.valueOf(request.getRefundType()), SECRET_KEY);
		return DigestUtils.sha256Hex(data);
	}

	protected String generateSignature(FptPayRetrieveRefundRequest request) {
		String data = String.join("|", request.getMerchantId(), request.getTerminalId(), request.getOrderId(),
				request.getTraceId(), SECRET_KEY);
		return DigestUtils.sha256Hex(data);
	}

	protected String generateSignature(FptPayRefundIpnRequest request) {
		StringBuilder sb = new StringBuilder();
		sb.append(Optional.ofNullable(request.getRefundDate()).orElse(""));
		sb.append(Optional.ofNullable(request.getRefundId()).map(String::valueOf).orElse(""));
		sb.append(Optional.ofNullable(request.getRefundAmount()).map(String::valueOf).orElse(""));
		sb.append(Optional.ofNullable(request.getRefundType()).map(String::valueOf).orElse(""));
		sb.append(Optional.ofNullable(request.getStatus()).map(String::valueOf).orElse(""));
		sb.append(SECRET_KEY);
		return DigestUtils.sha256Hex(sb.toString());
	}

	public boolean verify(FptPayIpnRequest request) {
		try {
			return request.getSignature().equals(generateSignature(request));
		} catch (Exception e) {
			logger.error("FPT Pay Ipn Request Invalid Signature.");
			logger.error(e.getMessage(), e);
		}
		return false;
	}

	public boolean verify(FptPayRefundIpnRequest request) {
		try {
			return request.getSignature().equals(generateSignature(request));
		} catch (Exception e) {
			logger.error("FPT Refund Ipn Request Invalid Signature.");
			logger.error(e.getMessage(), e);
		}
		return false;
	}

	protected String generateSignature(FptPayIpnRequest request) {
		StringBuilder sb = new StringBuilder();
		sb.append(Optional.ofNullable(request.getMerchantId()).orElse(""));
		sb.append(Optional.ofNullable(request.getTerminalId()).orElse(""));
		sb.append(Optional.ofNullable(request.getOrder()).map(FptPayOrder::getId).orElse(""));
		sb.append(Optional.ofNullable(request.getOrder()).map(FptPayOrder::getStatus).orElse(""));
		sb.append(Optional.ofNullable(request.getTxn()).map(FptPayTxn::getCode).orElse(""));
		sb.append(Optional.ofNullable(request.getTxn()).map(FptPayTxn::getAmount).orElse(""));
		sb.append(Optional.ofNullable(request.getTxn()).map(FptPayTxn::getFee).orElse(""));
		sb.append(Optional.ofNullable(request.getTxn()).map(FptPayTxn::getCurrency).orElse(""));
		sb.append(Optional.ofNullable(request.getPayment()).map(FptPayPayment::getMethod).orElse(""));
		sb.append(Optional.ofNullable(request.getPayment()).map(FptPayPayment::getCardBrand).orElse(""));
		sb.append(Optional.ofNullable(request.getPayment()).map(FptPayPayment::getCardBin).orElse(""));
		sb.append(Optional.ofNullable(request.getPayment()).map(FptPayPayment::getCardSuffix).orElse(""));
		sb.append(Optional.ofNullable(request.getToken()).map(FptPayToken::getValue).orElse(""));
		sb.append(Optional.ofNullable(request.getToken()).map(FptPayToken::getCardId).orElse(""));
		sb.append(Optional.ofNullable(request.getToken()).map(FptPayToken::getCardBrand).orElse(""));
		sb.append(Optional.ofNullable(request.getToken()).map(FptPayToken::getCardBin).orElse(""));
		sb.append(Optional.ofNullable(request.getToken()).map(FptPayToken::getCardSuffix).orElse(""));
		sb.append(Optional.ofNullable(request.getResult()).map(FptPayResult::getCode).orElse(""));
		sb.append(Optional.ofNullable(request.getResult()).map(FptPayResult::getExplicitCode).orElse(""));
		sb.append(SECRET_KEY);
		return DigestUtils.sha256Hex(sb.toString());
	}

	protected String toJsonStr(Object object) {
		return Try.of(() -> loggingMapper.writeValueAsString(object)).getOrElse("#ERROR");
	}

}
