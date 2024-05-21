package vn.paytech.payment.service.facade.payment.napas.connect;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;
import java.util.Optional;
import java.util.Properties;

import javax.annotation.PostConstruct;

import org.apache.tomcat.util.codec.binary.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.napas.NapasAccount;
import vn.paytech.payment.io.napas.NapasAcquirer;
import vn.paytech.payment.io.napas.NapasAuthorizationRequest;
import vn.paytech.payment.io.napas.NapasAuthorizeCredential;
import vn.paytech.payment.io.napas.NapasCard;
import vn.paytech.payment.io.napas.NapasGetDataKeyResponse;
import vn.paytech.payment.io.napas.NapasInputParameters;
import vn.paytech.payment.io.napas.NapasIpnData;
import vn.paytech.payment.io.napas.NapasIpnRequest;
import vn.paytech.payment.io.napas.NapasOAuthResponse;
import vn.paytech.payment.io.napas.NapasOrder;
import vn.paytech.payment.io.napas.NapasProvider;
import vn.paytech.payment.io.napas.NapasRefundRequest;
import vn.paytech.payment.io.napas.NapasRefundResponse;
import vn.paytech.payment.io.napas.NapasResponse;
import vn.paytech.payment.io.napas.NapasRetrieveResponse;
import vn.paytech.payment.io.napas.NapasRetrieveTokenResponse;
import vn.paytech.payment.io.napas.NapasSourceOfFunds;
import vn.paytech.payment.io.napas.NapasSubmerchant;
import vn.paytech.payment.io.napas.NapasTokenResult;
import vn.paytech.payment.io.napas.NapasTransaction;
import vn.paytech.payment.io.napas.NapasTransactionError;
import vn.paytech.payment.io.napas.mixin.NapasCardMixIn;
import vn.paytech.payment.io.napas.mixin.NapasSourceOfFundsMixIn;
import vn.paytech.payment.io.napas.mixin.NapasTokenResultMixIn;
import vn.paytech.payment.service.NapasRoutingService;
import vn.paytech.payment.service.facade.payment.napas.connect.io.NapasCredential;

@Service
public class NapasConnect {

	private static final Logger logger = LoggerFactory.getLogger(NapasConnect.class);

	@Autowired
	protected NapasRoutingService napasRoutingService;

	@Value("${napas.auth.endpoint}")
	protected String oauthEndpoint;

	@Value("${napas.auth.grantType}")
	protected String grantType;

	@Value("${napas.retrieve.endpoint}")
	protected String retrieveEndpoint;

	@Value("${napas.refund.endpoint}")
	protected String refundEndpoint;

	@Value("${napas.retrieveToken.endpoint}")
	protected String retrieveTokenEndpoint;

	@Value("${napas.authorize.endpoint}")
	protected String authorizeEndpoint;

	@Value("${napas.authorize.channel}")
	protected String authorizeChannel;

	@Value("${napas.authorize.cardScheme}")
	protected String authorizeCardScheme;

	@Value("${napas.authorize.enable3DSecure}")
	protected String authorizeEnable3DSecure;

	@Value("${napas.authorize.currency}")
	protected String authorizeCurrency;

	@Value("${napas.authorize.sourceOfFunds.type}")
	protected String authorizesourceOfFundsType;

	@Value("${napas.authorize.htmlForm.content}")
	protected String authorizeHtmlForm;

	@Value("${napas.auth.prefix:PAYTECHWL}")
	protected String napasServiceAccountPrefix;

	@Autowired
	protected RestTemplate restTemplate;

	protected ObjectMapper mapper;

	protected Properties napasCredentialProperties;

	protected Properties napasGatewayCodeProps;

	@PostConstruct
	protected void init() throws Exception {
		mapper = new ObjectMapper();
		mapper.addMixIn(NapasCard.class, NapasCardMixIn.class);
		mapper.addMixIn(NapasSourceOfFunds.class, NapasSourceOfFundsMixIn.class);
		mapper.addMixIn(NapasTokenResult.class, NapasTokenResultMixIn.class);
		napasCredentialProperties = PropertiesLoaderUtils
				.loadProperties(new ClassPathResource("credentials/napas/credentials.properties"));
		napasGatewayCodeProps = PropertiesLoaderUtils.loadProperties(new EncodedResource(
				new ClassPathResource("connect/napas/napas-gateway-code.properties"), StandardCharsets.UTF_8));
	}

	/**
	 * Authorize
	 * 
	 * @return Napas Payment Form HTML Content
	 */
	public String authorize(NapasPayment payment, NapasAuthorizeCredential authorizeCredential) throws Exception {
		NapasCredential credential = getNapasCredential(authorizeCredential.getAuthorizationId());
		NapasOAuthResponse oauthResponse = null;
		try {
			oauthResponse = getAccessToken(credential);
		} catch (Exception e) {
			logger.info(e.getMessage(), e);
		}
		if (oauthResponse == null) {
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT,
					"Không thể kết nối xác thực với nhà cung cấp, hãy thử lại sau.");
		}

		NapasInputParameters inputParameters = new NapasInputParameters();
		inputParameters.setClientIP(authorizeCredential.getIpAddress());
		inputParameters.setDeviceId(authorizeCredential.getDeviceId());
		inputParameters.setEnvironment(authorizeCredential.getEnviroment());
		inputParameters.setCardScheme(authorizeCardScheme);
		inputParameters.setEnable3DSecure(authorizeEnable3DSecure);

		NapasAuthorizationRequest authorizationRequestDto = new NapasAuthorizationRequest();
		authorizationRequestDto.setOrder(null);
		authorizationRequestDto.setInputParameters(inputParameters);
		NapasSourceOfFunds sourceOfFunds = new NapasSourceOfFunds();
		authorizationRequestDto.setApiOperation(authorizeCredential.getAuthenticationScheme().getOperation());
		authorizationRequestDto.setSourceOfFunds(sourceOfFunds);
		authorizationRequestDto.setChannel(authorizeChannel);

		// @formatter:off
		switch (authorizeCredential.getAuthenticationScheme()) {
		case PURCHASE_ACCOUNT:
			sourceOfFunds.setType("ACCOUNT");
			sourceOfFunds.setProvided(
					NapasProvider.builder()
					.account(NapasAccount.builder()
							.issuerCode(authorizeCredential.getBankCode())
							.accountName(authorizeCredential.getAccountName())
							.accountNumber(authorizeCredential.getAccountNumber())
							.identificationNumber(authorizeCredential.getAccountNumber())
							.build())
					.build());
			break;
		default:
			sourceOfFunds.setType("CARD");
			if (StringUtils.hasText(authorizeCredential.getDecryptedToken())) {
				sourceOfFunds.setToken(authorizeCredential.getDecryptedToken());
			} else {
				sourceOfFunds
						.setProvided(NapasProvider.builder()
								.card(new NapasCard(authorizeCredential.getAtmCardNo(), authorizeCredential.getCardDate(), authorizeCredential.getAtmCardHolder()))
								.build());
			}
		}
		// @formatter:on

		NapasOrder napasOrder = new NapasOrder();
		napasOrder.setId(payment.getId());
		napasOrder.setAmount(payment.getAmount());
		napasOrder.setCurrency(authorizeCurrency);
		napasOrder.setReference(payment.getDescription());
		authorizationRequestDto.setOrder(napasOrder);

		NapasSubmerchant submerchant = new NapasSubmerchant();
		submerchant.setCode(payment.getMerchantName());
		submerchant.setName(payment.getMerchantName());
		submerchant.setReferenceId(payment.getId());
		authorizationRequestDto.setSubmerchant(submerchant);

		String authorizeUrl = String.format(authorizeEndpoint, credential.getClientId(), payment.getId(),
				payment.getId(), oauthResponse.getAccessToken());

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		HttpEntity<NapasAuthorizationRequest> requestEntity = new HttpEntity<NapasAuthorizationRequest>(
				authorizationRequestDto, headers);

		try {
			logger.info("[{}]: Authorization Request Url  : {}", "NAPAS", authorizeUrl);
			logger.info("[{}]: Authorization Request Body : {}", "NAPAS",
					mapper.writeValueAsString(authorizationRequestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		NapasGetDataKeyResponse response = null;
		String responseStr = null;

		preAuthorize(authorizationRequestDto, payment, authorizeCredential);
		try {
			ResponseEntity<NapasGetDataKeyResponse> responseEntity = restTemplate.exchange(authorizeUrl, HttpMethod.PUT,
					requestEntity, NapasGetDataKeyResponse.class);
			response = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			logger.error(e.getMessage(), e);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}

		if (StringUtils.hasText(responseStr)) {
			try {
				response = mapper.readValue(responseStr, NapasGetDataKeyResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error("NAPAS ERROR Response : {}", responseStr);
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[{}]: Authorization Response Body : {}", "NAPAS", mapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		if (response == null) {
			throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT,
					"Không thể kết nối với nhà cung cấp, hãy thử lại sau.");
		}

		postAuthorize(response, payment, authorizeCredential);

		try {
			payment.setResponseDate(new Date());
			// @formatter:off
			String responseCode = Optional.of(response)
					.map(NapasGetDataKeyResponse::getResponse)
					.map(NapasResponse::getGatewayCode)
					.orElse(Optional.of(response)
						.map(NapasGetDataKeyResponse::getError)
						.map(NapasTransactionError::getCause).orElse(null)
					);
			String responseMessage = Optional.of(response)
					.map(NapasGetDataKeyResponse::getResponse)
					.map(NapasResponse::getMessage)
					.orElse(Optional.of(response)
						.map(NapasGetDataKeyResponse::getError)
						.map(NapasTransactionError::getExplanation).orElse(null)
					);
			Optional.of(response).map(NapasGetDataKeyResponse::getTransaction).map(NapasTransaction::getAcquirer).map(NapasAcquirer::getTransactionId).ifPresent(payment::setResponseTxn);
			payment.setResponseCode(responseCode);
			payment.setResponseMessage(responseMessage);
			payment.setTransId(payment.getResponseTxn());
			// @formatter:on
		} catch (Exception e) {
			logger.warn("Không thể lấy dữ liệu từ napas response.");
			logger.error(e.getMessage(), e);
		}

		switch (response.getResult()) {
		case "SUCCESS":
			break;
		default:
			throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT,
					Optional.ofNullable(response.getResponse()).map(NapasResponse::getGatewayCode)
							.map(this::getNapasMessage)
							.orElse(Optional.ofNullable(response.getError()).map(NapasTransactionError::getCause)
									.map(this::getNapasMessage)
									.orElse("Yêu cầu thanh toán không thành công, hãy thử lại sau.")));
		}

		String napasForm = authorizeHtmlForm;

		// @formatter:off
		napasForm = napasForm
						.replaceFirst(":MERCHANT_ID", credential.getClientId())
						.replaceFirst(":CLIENT_IP", authorizeCredential.getIpAddress())
						.replaceFirst(":DEVICE_ID", authorizeCredential.getDeviceId())
						.replaceFirst(":ENVIRONMENT", authorizeCredential.getEnviroment())
						.replaceFirst(":CARD_SCHEME", authorizeCardScheme)
						.replaceFirst(":ENABLE_3D_SECURE", authorizeEnable3DSecure)
						.replaceFirst(":ORDER_ID", payment.getId())
						.replaceFirst(":DATA_KEY", response.getDataKey())
						.replaceFirst(":NAPAS_KEY", response.getNapasKey())
						.replaceFirst(":API_OPERATION", authorizeCredential.getAuthenticationScheme().getOperation())
						.replaceFirst(":ORDER_REFERENCE", payment.getDescription())
						.replaceFirst(":SUBMERCHANT_CODE", payment.getMerchantName())
						.replaceFirst(":SUBMERCHANT_NAME", payment.getMerchantName())
						.replaceFirst(":SUBMERCHANT_REFERENCE_ID", payment.getId())
						.replaceFirst(":NAPAS_CHANNEL", authorizeChannel)
						.replaceFirst(":SOURCE_OF_FUNDS_TYPE", authorizesourceOfFundsType);
		// @formatter:on
		return napasForm;
	}

	/**
	 * Retrieve Napas Payment
	 */
	public NapasRetrieveResponse retrieve(NapasPayment payment) throws Exception {
		NapasCredential credential = getNapasCredential(payment);
		NapasOAuthResponse oauthResponse = getAccessToken(credential);

		String url = String.format(retrieveEndpoint, credential.getClientId(), payment.getId(),
				oauthResponse.getAccessToken());

		NapasRetrieveResponse response = null;
		String responseStr = null;
		preRetrieve(payment);
		try {
			ResponseEntity<NapasRetrieveResponse> responseEntity = restTemplate.getForEntity(url,
					NapasRetrieveResponse.class);
			response = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			logger.error(e.getMessage(), e);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}

		if (StringUtils.hasText(responseStr)) {
			try {
				response = mapper.readValue(responseStr, NapasRetrieveResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error("NAPAS ERROR Response : {}", responseStr);
				logger.error(e.getMessage(), e);
			}
		}

		postRetrieve(response, payment);

		try {
			logger.info("[{}]: Retrieve Response Body : {}", "NAPAS", mapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		return response;
	}

	/**
	 * Retrieve Napas Payment
	 */
	public NapasRefundResponse refund(NapasPayment payment, String refundId, long amount) throws Exception {
		NapasCredential credential = null;
		NapasOAuthResponse oauthResponse = null;
		String url = null;
		NapasRefundRequest refundRequestDto = null;

		try {
			credential = getNapasCredential(payment);
			oauthResponse = getAccessToken(credential);
			url = String.format(refundEndpoint, credential.getClientId(), payment.getId(), refundId,
					oauthResponse.getAccessToken());
			refundRequestDto = new NapasRefundRequest();
			refundRequestDto.setApiOperation("REFUND_DOMESTIC");
			NapasTransaction napasTransaction = new NapasTransaction();
			napasTransaction.setAmount(amount);
			napasTransaction.setCurrency("VND");
			refundRequestDto.setTransaction(napasTransaction);
			refundRequestDto.setChannel(authorizeChannel);
		} catch (Exception e) {
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, "Khởi tạo request thất bại.");
		}

		HttpEntity<NapasRefundRequest> requestEntity = new HttpEntity<>(refundRequestDto);

		try {
			logger.info("[{}]: Refund Request Url  : {}", "NAPAS", url);
			logger.info("[{}]: Refund Request Body : {}", "NAPAS", mapper.writeValueAsString(refundRequestDto));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		NapasRefundResponse response = null;
		String responseStr = null;
		try {
			ResponseEntity<NapasRefundResponse> responseEntity = restTemplate.exchange(url, HttpMethod.PUT,
					requestEntity, NapasRefundResponse.class);
			response = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			logger.error(e.getMessage(), e);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}

		if (StringUtils.hasText(responseStr)) {
			try {
				response = mapper.readValue(responseStr, NapasRefundResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error("NAPAS ERROR Response : {}", responseStr);
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[{}]: Refund Response Body : {}", "NAPAS", mapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		return response;
	}

	public NapasRetrieveTokenResponse retrieveToken(NapasPayment payment) throws Exception {
		NapasRetrieveTokenResponse response = null;
		NapasCredential credential = getNapasCredential(payment);
		NapasOAuthResponse oauthResponse = getAccessToken(credential);

		String url = String.format(retrieveTokenEndpoint, credential.getClientId(), payment.getId(),
				oauthResponse.getAccessToken());

		String responseStr = null;
		try {
			ResponseEntity<NapasRetrieveTokenResponse> responseEntity = restTemplate.getForEntity(url,
					NapasRetrieveTokenResponse.class);
			response = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			logger.error(e.getMessage(), e);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}

		if (StringUtils.hasText(responseStr)) {
			try {
				response = mapper.readValue(responseStr, NapasRetrieveTokenResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error("NAPAS ERROR Response : {}", responseStr);
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("[{}]: Retrieve Token Response Body : {}", "NAPAS", mapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		return response;
	}

	/**
	 * Auth with Napas
	 */
	public NapasOAuthResponse getAccessToken(NapasCredential credential) throws Exception {
		// @formatter:off
		String url = UriComponentsBuilder.fromHttpUrl(oauthEndpoint)
				.queryParam("grant_type", grantType)
				.queryParam("client_id", credential.getClientId())
				.queryParam("client_secret", credential.getClientSecret())
				.queryParam("username", credential.getUsername())
				.queryParam("password", credential.getPassword())
				.toUriString();
		// @formatter:on
		NapasOAuthResponse response = restTemplate.postForObject(url, null, NapasOAuthResponse.class);
		return response;
	}

	/**
	 * Retrieve Napas Ipn Data
	 */
	public NapasIpnData verifyIpnRequest(NapasIpnRequest ipnRequest, NapasPayment payment) {
		// @formatter:off
		try {
			preVerifyIpnRequest(ipnRequest, payment);
			logger.info("NapasIpnRequest : {}", mapper.writeValueAsString(ipnRequest));
			String checksum = getCheckSum(ipnRequest.getNapasResult().getData() + getNapasCredential(payment).getClientSecret()).toUpperCase();
			logger.info("Napas Generated Checksum : {}", checksum);
			if (ipnRequest.getNapasResult().getChecksum().endsWith(checksum)) {
				NapasIpnData rs = mapper.readValue(new String(Base64.decodeBase64(ipnRequest.getNapasResult().getData().getBytes())), NapasIpnData.class);
				postVerifyIpnRequest(rs, payment);
				rs.setMessage(getIpnDataMessage(rs));
				logger.info("NapasIpnData : {}", mapper.writeValueAsString(rs));
				return rs;
			}
		} catch (RestException e) {
			logger.error(e.getMessage(), e);
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		throw new RestException(CommonCode.REQUEST_INVALID, "Ipn Result Data không hợp lệ.");
		// @formatter:on
	}

	// ------------------- UTILS -------------------

	protected String getIpnDataMessage(NapasIpnData ipnData) {
		try {
			if (ipnData.getPaymentResult().getResponse() != null) {
				return getNapasMessage(ipnData.getPaymentResult().getResponse().getGatewayCode());
			}
			return getNapasMessage(ipnData.getPaymentResult().getError().getCause());
		} catch (Exception e) {
			return null;
		}
	}

	protected String getNapasMessage(String gatewayCode) {
		return napasGatewayCodeProps.getProperty(gatewayCode);
	}

	protected String getCheckSum(String data) throws Exception {
		return toHexString(getSHA(data));
	}

	protected byte[] getSHA(String input) throws Exception {
		MessageDigest md = MessageDigest.getInstance("SHA-256");
		return md.digest(input.getBytes(StandardCharsets.UTF_8));
	}

	protected String toHexString(byte[] hash) {
		BigInteger number = new BigInteger(1, hash);
		StringBuilder hexString = new StringBuilder(number.toString(16));
		while (hexString.length() < 32) {
			hexString.insert(0, '0');
		}
		return hexString.toString();
	}

	@Deprecated
	protected NapasCredential getNapasCredential(Order order) {
		return getNapasCredential(napasRoutingService
				.findNapasRouting(order.getChannel().toUpperCase(), order.getProviderCode().toUpperCase())
				.orElseThrow(() -> new RestException(CommonCode.FEATURE_NOT_AVAILABLE)).getName());
	}

	protected NapasCredential getNapasCredential(NapasPayment napasPayment) {
		return getNapasCredential(String.format("%s%s", napasServiceAccountPrefix, napasPayment.getType()));
	}

	public NapasCredential getNapasCredential(String accountName) {
		// @formatter:off
		return new NapasCredential(
				napasCredentialProperties.getProperty(String.format("napas.credential.%s.clientId", accountName)),
				napasCredentialProperties.getProperty(String.format("napas.credential.%s.clientSecret", accountName)),
				napasCredentialProperties.getProperty(String.format("napas.credential.%s.username", accountName)),
				napasCredentialProperties.getProperty(String.format("napas.credential.%s.password", accountName))
		);
		// @formatter:on
	}

	// -------------------- TESTING --------------------

	protected void preAuthorize(NapasAuthorizationRequest requestDto, NapasPayment payment,
			NapasAuthorizeCredential authorizeCredential) {

	}

	protected void postAuthorize(NapasGetDataKeyResponse response, NapasPayment payment,
			NapasAuthorizeCredential authorizeCredential) {

	}

	protected void preRetrieve(NapasPayment payment) {

	}

	protected void postRetrieve(NapasRetrieveResponse response, NapasPayment payment) {

	}

	protected void preVerifyIpnRequest(NapasIpnRequest ipnRequest, NapasPayment payment) {

	}

	protected void postVerifyIpnRequest(NapasIpnData ipnData, NapasPayment payment) {

	}
}
