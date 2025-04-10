package vn.paytech.payment.core.handler.card.international.fptpay.connect;

import java.util.Optional;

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

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayCard;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayCustomer;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayDevice;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayMethod;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayOrder;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayToken;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.request.FptPayRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.request.FtpPayRequestParam;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.response.FptPayResponse;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.ipn.FptPayIpnRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.retrieve.FptPayRetrieveRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.retrieve.FptPayRetrieveResponse;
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
	
	@Value("${fptpay.config.token_transaction_type:MIT}")
	protected String TOKEN_TRANSACTION_TYPE;

	@Value("${fptpay.auth.merchant_id}")
	protected String MERCHANT_ID;

	@Value("${fptpay.auth.terminal_id}")
	protected String TERMINAL_ID;

	@Value("${fptpay.auth.secret_key}")
	protected String SECRET_KEY;

	@Value("${fptpay.config.return_url}")
	protected String RETURN_URL;

	@Value("${fptpay.config.cancel_url}")
	protected String CANCEL_URL;

	@SneakyThrows
	public FptPayResponse init(FtpPayRequestParam param) {
		// @formatter:off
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
					.currency("VND")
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
							.transactionType(TOKEN_TRANSACTION_TYPE)
							.build())
					.orElse(null))
			.returnToken(param.isReturnToken())
			.returnUrl(RETURN_URL)
			.cancelUrl(CANCEL_URL)
			.build();
		requestDto.setSignature(generateSignature(requestDto));
		
		logger.info("[FPT PAY] Init Payment Request Url    : {}", url);
		logger.info("[FPT PAY] Init Payment Request Body   : {}", mapper.writeValueAsString(requestDto));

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

		logger.info("[FPT PAY] Init Payment Response Body   : {}", responseStr);
		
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
		logger.info("[FPT PAY] Retrieve Payment Request Body   : {}", mapper.writeValueAsString(requestDto));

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

		logger.info("[FPT PAY] Retrieve Payment Response Body   : {}", responseStr);
		
		if(response == null) {
			throw new RestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT);
		}
		
		return response;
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

	public boolean verify(FptPayIpnRequest ipnRequest) {
		return true;
	}

}
