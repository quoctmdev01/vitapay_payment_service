package vn.paytech.payment.service.facade.payment.mpgs.connect;

import java.util.Optional;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import brave.Tracer;
import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JCode.BankCode;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.mpgs.AddressDto;
import vn.paytech.payment.io.mpgs.ApprovePaymentRequestDto;
import vn.paytech.payment.io.mpgs.ApprovePaymentResponseDto;
import vn.paytech.payment.io.mpgs.AuthenticatePayerRequestDto;
import vn.paytech.payment.io.mpgs.AuthenticatePayerResponseDto;
import vn.paytech.payment.io.mpgs.AuthenticationDto;
import vn.paytech.payment.io.mpgs.BrowserDetailsDto;
import vn.paytech.payment.io.mpgs.CardDto;
import vn.paytech.payment.io.mpgs.CreateTokenRequestDto;
import vn.paytech.payment.io.mpgs.CreateTokenResponseDto;
import vn.paytech.payment.io.mpgs.DeleteTokenResponseDto;
import vn.paytech.payment.io.mpgs.DeviceDto;
import vn.paytech.payment.io.mpgs.InitAuthenticationReponseDto;
import vn.paytech.payment.io.mpgs.InitAuthenticationRequestDto;
import vn.paytech.payment.io.mpgs.OrderDto;
import vn.paytech.payment.io.mpgs.ProvidedDto;
import vn.paytech.payment.io.mpgs.SessionCreateResponseDto;
import vn.paytech.payment.io.mpgs.SessionDto;
import vn.paytech.payment.io.mpgs.SourceOfFundsDto;
import vn.paytech.payment.io.mpgs.SubMerchantDto;
import vn.paytech.payment.io.mpgs.TokenDto;
import vn.paytech.payment.io.mpgs.TransactionDto;
import vn.paytech.payment.io.mpgs.TransactionRefundRequestDto;
import vn.paytech.payment.io.mpgs.TransactionRefundResponseDto;
import vn.paytech.payment.service.facade.payment.mpgs.authorize.io.MpgsAuthorizeCredential;
import vn.paytech.payment.service.facade.payment.mpgs.connect.io.MpgsApprovePaymentCredential;
import vn.paytech.payment.utils.Utils;

@Component
@RequiredArgsConstructor
public class MpgsConnect {

	private static final Logger logger = LoggerFactory.getLogger(MpgsConnect.class);

	protected final Environment env;
	protected final Tracer tracer;
	protected final RestTemplate restTemplate;
	protected final ObjectMapper objectMapper;

	@Value("${mpgs.session.create.endpoint}")
	protected String URL_CREATE_SESSION;

	@Value("${mpgs.token.retrieve.endpoint}")
	protected String URL_RETRIEVE_TOKEN;

	@Value("${mpgs.token.delete.endpoint}")
	protected String URL_DELETE_TOKEN;

	@Value("${mpgs.transaction.operation.endpoint}")
	protected String URL_TRANSACTION_OPERATION;

	@Value("${mpgs.auth.merchantId}")
	protected String MERCHANT_ID;

	@Value("${mpgs.auth.username}")
	protected String USERNAME;

	@Value("${mpgs.auth.password}")
	protected String PASSWORD;

	@Value("${mpgs.transaction.postInit.sleepTime:9000}")
	protected long postInitAuthenticationSleepTime;

	protected HttpHeaders commonHeaders;

	@PostConstruct
	protected void init() {
		commonHeaders = new HttpHeaders();
		commonHeaders.setBasicAuth(USERNAME, PASSWORD);
		commonHeaders.setContentType(MediaType.APPLICATION_JSON);
	}

	public SessionCreateResponseDto createSession() {
		String url = URL_CREATE_SESSION;
		HttpEntity<String> request = new HttpEntity<>("", commonHeaders);
		ResponseEntity<SessionCreateResponseDto> response = restTemplate.postForEntity(url, request,
				SessionCreateResponseDto.class);
		return response.getBody();
	}

	/**
	 * Init Authentication
	 * 
	 * @param payment             : Payment
	 * @param merchant            : Enable SubMerchant if not null
	 * @param authorizeCredential : Authorize Credential
	 */
	public InitAuthenticationReponseDto initAuthentication(Payment payment, Merchant merchant,
			MpgsAuthorizeCredential authorizeCredential) throws Exception {

		InitAuthenticationRequestDto requestDto = new InitAuthenticationRequestDto();
		AuthenticationDto authenticationDto = new AuthenticationDto();
		authenticationDto.setAcceptVersions("3DS1,3DS2");
		authenticationDto.setChannel("PAYER_BROWSER");
		authenticationDto.setPurpose("PAYMENT_TRANSACTION");
		requestDto.setAuthentication(authenticationDto);
		requestDto.setCorrelationId(payment.getId());

		// bổ sung subMerchant
		requestDto.setOrder(new OrderDto());
		requestDto.getOrder().setCurrency("VND");

		SubMerchantDto subMerchant = new SubMerchantDto();
		requestDto.getOrder().setSubMerchant(subMerchant);
		if (merchant != null) {
			subMerchant.setIdentifier(merchant.getMpgsIdentifier());
			subMerchant.setTradingName(merchant.getMpgsTradingName());
			subMerchant.setRegisteredName(merchant.getMpgsRegisteredName());
			subMerchant.setPhone(merchant.getPartnerPhone());
			subMerchant.setEmail(merchant.getPartnerEmail());
			subMerchant.setBankIndustryCode(merchant.getMpgsBankIndustryCode());
			AddressDto address = new AddressDto();
			address.setCity(merchant.getCity());
			address.setCompany(merchant.getCompany());
			address.setCountry(merchant.getCountry());
			address.setStreet(merchant.getStreet());
			subMerchant.setAddress(address);
		}

		requestDto.setApiOperation("INITIATE_AUTHENTICATION");

		switch (authorizeCredential.getAuthenticationScheme()) {
		case SESSION:
			requestDto.setSession(new SessionDto(authorizeCredential.getCredential()));
			break;
		case TOKEN:
			requestDto.setSourceOfFunds(new TokenDto(authorizeCredential.getCredential(), "SCHEME_TOKEN"));
			break;
		default:
			throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE,
					"Phương thức xác thực MPGS không hỗ trợ : " + authorizeCredential.getAuthenticationScheme().name());
		}

		HttpEntity<InitAuthenticationRequestDto> request = new HttpEntity<>(requestDto, commonHeaders);

		String url = String.format(URL_TRANSACTION_OPERATION, payment.getOrderId(), payment.getId());

		try {
			logger.info("[MPGS Init Authentication] Request Url : {}", url);
			logger.info("[MPGS Init Authentication] Request Body : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}
		InitAuthenticationReponseDto response = null;
		String responseStr = null;

		try {
			ResponseEntity<InitAuthenticationReponseDto> requestEntity = restTemplate.exchange(url, HttpMethod.PUT,
					request, InitAuthenticationReponseDto.class);
			response = requestEntity.getBody();
		} catch (HttpClientErrorException e) {
			responseStr = e.getResponseBodyAsString();
			logger.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			logger.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			response = null;
			logger.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			response = null;
			logger.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			response = null;
			logger.error(e.getMessage(), e);
		}

		if (StringUtils.hasText(responseStr)) {
			try {
				logger.info("[MPGS Init Authentication] Raw Body: {}", responseStr);
				response = objectMapper.readValue(responseStr, InitAuthenticationReponseDto.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[MPGS Init Authentication] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		if (response == null) {
			throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT,
					"Hệ thống đang bận, hãy thử lại sau.");
		}

		if (Utils.isNotEmpty(response.getResponse())
				&& response.getResponse().getGatewayRecommendation().equals("PROCEED")
				&& response.getResult().equals("SUCCESS")) {

			Optional<String> cardNumber = Optional.ofNullable(response)
					.map(InitAuthenticationReponseDto::getSourceOfFunds).map(SourceOfFundsDto::getProvided)
					.map(ProvidedDto::getCard).map(CardDto::getNumber);

			if (!cardNumber.isPresent()) {
				logger.warn("Không thể detect được số thẻ của user khi init authentication. Response initAuthen: {}",
						objectMapper.writeValueAsString(response));
				throw new RestException(BankCode.BANK_MSG, "Thẻ không hợp lệ, vui lòng liên hệ CSKH để được hỗ trợ!");
			}

			if (cardNumber.get().startsWith("511957") && cardNumber.get().endsWith("0106")) {
				logger.warn("Thẻ không hợp lệ, vui lòng liên hệ CSKH để được hỗ trợ");
				throw new RestException(BankCode.BANK_MSG,
						"Thẻ không hợp lệ, vui lòng liên hệ CSKH để được hỗ trợ. Mã hỗ trợ : "
								+ tracer.currentSpan().context().traceIdString());
			}

			// nếu là thẻ Visa thì bắt buộc đợi 9s ??? (hỏi VPBank nhưng chưa có trả lời)
			// hoặc nếu là thẻ mastercard credit thì cũng phải đợi 9s ??? (hỏi VPBank nhưng
			// chưa có trả lời)
			if (response.getSourceOfFunds().getProvided().getCard().getBrand().equals("VISA")
					|| (response.getSourceOfFunds().getProvided().getCard().getBrand().equals("MASTERCARD") && response
							.getSourceOfFunds().getProvided().getCard().getFundingMethod().equals("CREDIT"))) {
				logger.info("[Init Authentication] Post Init Sleeping !!!");
				Thread.sleep(postInitAuthenticationSleepTime);
			}
			return response;
		}

		throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Hệ thống đang bận, hãy thử lại sau.");
	}

	public AuthenticatePayerResponseDto authenticatePayer(Payment payment, String redirectResponseUrl,
			MpgsAuthorizeCredential authorizeCredential) {

		AuthenticatePayerRequestDto requestDto = new AuthenticatePayerRequestDto();
		requestDto.setAuthentication(new AuthenticationDto());
		requestDto.getAuthentication().setRedirectResponseUrl(redirectResponseUrl);
		requestDto.setCorrelationId(payment.getId());
		requestDto.setDevice(new DeviceDto());
		requestDto.getDevice().setBrowser("MOZILLA");
		requestDto.getDevice().setIpAddress("127.0.0.1");
		requestDto.getDevice().setBrowserDetails(
				new BrowserDetailsDto("FULL_SCREEN", "application/json", 24, true, "en-US", 640, 480, 273));
		requestDto.setOrder(new OrderDto());
		requestDto.getOrder().setCurrency("VND");
		requestDto.getOrder().setAmount(payment.getAmount());
		requestDto.setApiOperation("AUTHENTICATE_PAYER");

		switch (authorizeCredential.getAuthenticationScheme()) {
		case SESSION:
			requestDto.setSession(new SessionDto(authorizeCredential.getCredential()));
			break;
		case TOKEN:
			requestDto.setSourceOfFunds(new TokenDto(authorizeCredential.getCredential()));
			break;
		default:
			throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE,
					"Phương thức xác thực MPGS không hỗ trợ : " + authorizeCredential.getAuthenticationScheme().name());
		}

		HttpEntity<AuthenticatePayerRequestDto> request = new HttpEntity<>(requestDto, commonHeaders);

		String url = String.format(URL_TRANSACTION_OPERATION, payment.getOrderId(), payment.getId());

		try {
			logger.info("[MPGS Authenticate Payer] Request Url  : {}", url);
			logger.info("[MPGS Authenticate Payer] Body Request : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		AuthenticatePayerResponseDto response = null;
		String responseStr = null;

		try {
			ResponseEntity<AuthenticatePayerResponseDto> requestEntity = restTemplate.exchange(url, HttpMethod.PUT,
					request, AuthenticatePayerResponseDto.class);
			response = requestEntity.getBody();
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

		if (StringUtils.hasText(responseStr)) {
			try {
				logger.info("[MPGS Authenticate Payer] Response Raw Body : {}", responseStr);
				response = objectMapper.readValue(responseStr, AuthenticatePayerResponseDto.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[MPGS Authenticate Payer] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		if (response == null) {
			throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT,
					"Không thể khởi tạo thanh toán, vui lòng thử lại sau.");
		}

		if (response.getAuthentication() == null) {
			logger.error("authenticatePayerResponse.authentication null");
			throw new RestException(BankCode.BANK_MSG, "Không thể khởi tạo thanh toán, vui lòng thử lại sau.");
		}

		if (Utils.isEmpty(response.getAuthentication().getRedirectHtml())) {
			logger.error("authenticatePayerResponse.authentication.redirectHtml null");
			throw new RestException(BankCode.BANK_MSG, "Không thể khởi tạo thanh toán, vui lòng thử lại sau.");
		}

		if (response.getResponse() == null) {
			logger.error("authenticatePayerResponse.response null");
			throw new RestException(BankCode.BANK_MSG, "Không thể khởi tạo thanh toán, vui lòng thử lại sau.");
		}

		if (!response.getResponse().getGatewayRecommendation().equals("PROCEED")) {
			logger.error("authenticatePayerResponse.response.gatewayRecommendation != PROCEED");
			throw new RestException(BankCode.BANK_MSG, "Không thể khởi tạo thanh toán, vui lòng thử lại sau.");
		}

		if (!response.getResponse().getGatewayRecommendation().equals("PROCEED")) {
			logger.error("authenticatePayerResponse.response.gatewayRecommendation != PROCEED");
			throw new RestException(BankCode.BANK_MSG, BankCode.BANK_MSG.getCode());
		}

		return response;
	}

	public ApprovePaymentResponseDto approvePayment(Payment payment, Merchant merchant,
			MpgsApprovePaymentCredential credential) {
		String url = String.format(URL_TRANSACTION_OPERATION, payment.getOrderId(), payment.getRefId());

		ApprovePaymentRequestDto requestDto = new ApprovePaymentRequestDto();
		requestDto.setApiOperation("PAY");
		AuthenticationDto authentication = new AuthenticationDto();
		authentication.setTransactionId(payment.getId());

		OrderDto orderDto = new OrderDto();
		orderDto.setAmount(payment.getAmount());
		orderDto.setCurrency("VND"); // to-do
		orderDto.setReference(payment.getOrderId());
		requestDto.setOrder(orderDto);
		TransactionDto transactionDto = new TransactionDto();
		transactionDto.setReference(payment.getId());
		requestDto.setTransaction(transactionDto);
		requestDto.setAuthentication(authentication);

		switch (credential.getMpgsAuthenticationScheme()) {
		case SESSION:
			requestDto.setSession(new SessionDto(credential.getCredential()));
			break;
		case TOKEN:
			SourceOfFundsDto sourceOfFundsDto = new SourceOfFundsDto();
			ProvidedDto providedDto = new ProvidedDto();
			CardDto cardDto = new CardDto();
			cardDto.setSecurityCode(credential.getCardSecurityCode());
			providedDto.setCard(cardDto);
			sourceOfFundsDto.setProvided(providedDto);
			sourceOfFundsDto.setToken(credential.getCredential());
			requestDto.setSourceOfFunds(sourceOfFundsDto);
			break;
		default:
			throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE,
					"Phương thức xác thực MPGS không hỗ trợ : " + credential.getMpgsAuthenticationScheme().name());
		}

		SubMerchantDto subMerchant = new SubMerchantDto();
		requestDto.getOrder().setSubMerchant(subMerchant);
		if (merchant != null) {
			subMerchant.setIdentifier(merchant.getMpgsIdentifier());
			subMerchant.setTradingName(merchant.getMpgsTradingName());
			subMerchant.setRegisteredName(merchant.getMpgsRegisteredName());
			subMerchant.setPhone(merchant.getPartnerPhone());
			subMerchant.setEmail(merchant.getPartnerEmail());
			subMerchant.setBankIndustryCode(merchant.getMpgsBankIndustryCode());
			AddressDto address = new AddressDto();
			address.setCity(merchant.getCity());
			address.setCompany(merchant.getCompany());
			address.setCountry(merchant.getCountry());
			address.setStreet(merchant.getStreet());
			subMerchant.setAddress(address);
		}

		try {
			logger.info("[MPGS Approve Payment] Request Url  : {}", url);
			logger.info("[MPGS Approve Payment] Request Body : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		HttpEntity<ApprovePaymentRequestDto> requestEntity = new HttpEntity<>(requestDto, commonHeaders);
		ApprovePaymentResponseDto response = null;
		String responseStr = null;
		try {
			ResponseEntity<ApprovePaymentResponseDto> responseEntity = restTemplate.exchange(url, HttpMethod.PUT,
					requestEntity, ApprovePaymentResponseDto.class);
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
				response = objectMapper.readValue(responseStr, ApprovePaymentResponseDto.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[MPGS Approve Payment] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}
		return response;
	}

	public CreateTokenResponseDto getTokenBySessionId(String sessionId) {

		CreateTokenRequestDto requestDto = new CreateTokenRequestDto(new SessionDto(sessionId));
		HttpEntity<CreateTokenRequestDto> requestEntity = new HttpEntity<>(requestDto, commonHeaders);
		CreateTokenResponseDto response = null;
		String responseStr = null;

		try {
			logger.info("[MPGS Retrieve Token] Request Url  : {}", URL_RETRIEVE_TOKEN);
			logger.info("[MPGS Retrieve Token] Request Body : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		try {
			ResponseEntity<CreateTokenResponseDto> responseEntity = restTemplate.exchange(URL_RETRIEVE_TOKEN,
					HttpMethod.POST, requestEntity, CreateTokenResponseDto.class);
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
				response = objectMapper.readValue(responseStr, CreateTokenResponseDto.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[MPGS Retrieve Token] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		if (response == null) {
			throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT,
					"Hệ thống đang bận, hãy thử lại sau.");
		}

		return response;
	}

	public TransactionRefundResponseDto refundPayment(Payment payment, String refundId, long amount) {
		String url = String.format(URL_TRANSACTION_OPERATION, payment.getOrderId(), refundId);

		TransactionRefundRequestDto requestDto = new TransactionRefundRequestDto();
		requestDto.setApiOperation("REFUND");
		TransactionDto transactionDto = new TransactionDto();
		transactionDto.setAmount(amount);
		transactionDto.setCurrency("VND");
		requestDto.setTransaction(transactionDto);

		try {
			logger.info("[MPGS Refund] Request Url  : {}", url);
			logger.info("[MPGS Refund] Request Body : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		HttpEntity<TransactionRefundRequestDto> requestEntity = new HttpEntity<>(requestDto, commonHeaders);
		TransactionRefundResponseDto response = null;
		String responseStr = null;
		try {
			ResponseEntity<TransactionRefundResponseDto> responseEntity = restTemplate.exchange(url, HttpMethod.PUT,
					requestEntity, TransactionRefundResponseDto.class);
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
				response = objectMapper.readValue(responseStr, TransactionRefundResponseDto.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[MPGS Refund] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		if (response == null) {
			throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT,
					"Hệ thống đang bận, hãy thử lại sau.");
		}

		return response;
	}

	public TransactionRefundResponseDto voidPayment(Payment payment, String voidId) {
		String url = String.format(URL_TRANSACTION_OPERATION, payment.getOrderId(), voidId);

		TransactionRefundRequestDto requestDto = new TransactionRefundRequestDto();
		requestDto.setApiOperation("VOID");
		TransactionDto transactionDto = new TransactionDto();
		transactionDto.setTargetTransactionId(payment.getRefId());
		requestDto.setTransaction(transactionDto);

		try {
			logger.info("[MPGS Void] Request Url  : {}", url);
			logger.info("[MPGS Void] Request Body : {}", objectMapper.writeValueAsString(requestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		HttpEntity<TransactionRefundRequestDto> requestEntity = new HttpEntity<>(requestDto, commonHeaders);
		TransactionRefundResponseDto response = null;
		String responseStr = null;
		try {
			ResponseEntity<TransactionRefundResponseDto> responseEntity = restTemplate.exchange(url, HttpMethod.PUT,
					requestEntity, TransactionRefundResponseDto.class);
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
				response = objectMapper.readValue(responseStr, TransactionRefundResponseDto.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[MPGS Void] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		if (response == null) {
			throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT,
					"Hệ thống đang bận, hãy thử lại sau.");
		}

		return response;
	}

	public ApprovePaymentResponseDto retrieveTransaction(Payment payment, String transactionId) {
		String url = String.format(URL_TRANSACTION_OPERATION, payment.getOrderId(), transactionId);

		logger.info("[MPGS Retrieve Transaction] Request Url : {}", url);

		HttpEntity<TransactionRefundRequestDto> requestEntity = new HttpEntity<>(commonHeaders);
		ApprovePaymentResponseDto response = null;
		String responseStr = null;
		try {
			ResponseEntity<ApprovePaymentResponseDto> responseEntity = restTemplate.exchange(url, HttpMethod.GET,
					requestEntity, ApprovePaymentResponseDto.class);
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
				response = objectMapper.readValue(responseStr, ApprovePaymentResponseDto.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[MPGS Retrieve Transaction] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		if (response == null) {
			throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT,
					"Hệ thống đang bận, hãy thử lại sau.");
		}

		return response;
	}

	public DeleteTokenResponseDto deleteToken(String tokenId) {
		String url = String.format(URL_DELETE_TOKEN, tokenId);
		logger.info("[MPGS Delete Token] Request Url : {}", url);

		HttpEntity<?> requestEntity = new HttpEntity<>(commonHeaders);
		DeleteTokenResponseDto response = null;
		String responseStr = null;
		try {
			ResponseEntity<DeleteTokenResponseDto> responseEntity = restTemplate.exchange(url, HttpMethod.GET,
					requestEntity, DeleteTokenResponseDto.class);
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
				response = objectMapper.readValue(responseStr, DeleteTokenResponseDto.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[MPGS Delete Token] Response Body : {}", objectMapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		if (response == null) {
			throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT,
					"Hệ thống đang bận, hãy thử lại sau.");
		}

		return response;
	}

}