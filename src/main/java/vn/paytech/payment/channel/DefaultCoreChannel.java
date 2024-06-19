package vn.paytech.payment.channel;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import brave.Tracer;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.config.LoggingInterceptor;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Promotion;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.TransactionBean;
import vn.paytech.payment.io.ipn.IpnAccount;
import vn.paytech.payment.io.ipn.IpnCard;
import vn.paytech.payment.io.ipn.IpnRequest;
import vn.paytech.payment.io.ipn.IpnSourceOfFunds;
import vn.paytech.payment.io.promotion.PromotionVO;
import vn.paytech.payment.io.token.SavedTokenVO;
import vn.paytech.payment.io.vitapay.OrderVO;
import vn.paytech.payment.security.ChannelAuthenticator;
import vn.paytech.payment.service.PromotionService;
import vn.paytech.payment.service.promotion.CorePromotion;
import vn.paytech.payment.utils.AssertUtil;

@Primary
@Component
@Scope("prototype")
public class DefaultCoreChannel extends CoreChannel {

	private static final Logger logger = LoggerFactory.getLogger(DefaultCoreChannel.class);

	@Autowired
	protected ObjectMapper mapper;

	@Autowired
	protected RestTemplate restTemplate;

	@Autowired
	protected Tracer tracer;

	@Autowired
	protected PromotionService promotionService;

	protected Merchant config;
	protected String[] ipnBodyRequestFields;
	protected ChannelAuthenticator authenticator;
	protected CorePromotion corePromotion;

	private DateFormat dateFormat;

	@Value("${config.channel.datetime.pattern:yyyy-MM-dd HH:mm:ss.SSS}")
	private String dateTimePattern;

	@PostConstruct
	private void init() {
		dateFormat = new SimpleDateFormat(dateTimePattern);
	}

	@Override
	public ChannelAuthenticator getAuthenticator() {
		return authenticator;
	}

	@Override
	public Merchant getConfig() {
		return config;
	}

	@Override
	public CorePromotion getCorePromotion() {
		return corePromotion;
	}
	
	/**
	 * Tìm và khởi tạo CorePromotion
	 */
	public void initCorePromotion(CorePromotion corePromotion) {
		OrderVO orderVO = new OrderVO();
		BeanUtils.copyProperties(order, orderVO);
		corePromotion.setBean(new TransactionBean(orderVO));
		List<PromotionVO> promotionVOs = promotionService.findPromotions(order, PromotionStatus.LOCKED).stream()
				.map(Promotion::getVO).collect(Collectors.toList());
		corePromotion.setPromotions(promotionVOs);
		corePromotion.getBean().setPromotions(promotionVOs);
		this.corePromotion = corePromotion;
	}

	@Override
	public void doApprove() throws Exception {
		logger.info("[CHANNEL {}] Approve - Unimplement.", config.getChannel());
	}

	@Override
	public void doIpn() throws Exception {
		logger.info("[CHANNEL {}] Ipn.", config.getChannel());
		String url = Optional.ofNullable(config).flatMap(m -> Optional.ofNullable(m.getIpnEndpoint()))
				.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR, "Không tìm thấy cấu hình ipn."));

		// @formatter:off
		IpnRequest originIpnRequest = IpnRequest.builder()
				.transactionId(transaction.getId())
				.orderId(order.getId())
				.billId(order.getBillId())
				.refId(order.getRefId())
				.amount(order.getAmount())
				.fee(transaction.getFee())
				.method(transaction.getMethod())
				.moreInfo(order.getMoreInfo())
				.sourceOfFunds(
					IpnSourceOfFunds.builder()
						.card(
							Optional.ofNullable(payment) 
								.map(Payment::getMethod)
								.filter(Method.CARD.name()::equals)
								.map(method -> IpnCard.builder()
									.nameOnCard(payment.getBankAccountName())
									.cardNumber(payment.getCardNumber())
									.cardBrand(payment.getCardBrand())
									.cardScheme(payment.getCardScheme())
									.cardFundingMethod(payment.getCardFundingMethod()).build())
								.orElse(null))
						.account(
							Optional.ofNullable(payment) 
								.map(Payment::getMethod)
								.filter(Method.DOMESTIC_BANK_ACCOUNT_NUMBER.name()::equals)
								.map(method -> IpnAccount.builder()
									.accountName(payment.getBankAccountName())
									.accountNumber(payment.getBankAccountNumber())
									.build())
								.orElse(null))
						.build()
				)
				.paymentDateTime(dateFormat.format(transaction.getUpdateDate()))
				.bankCode(transaction.getBankCode())
				.status("000")
				.message("SUCCESS")
				.token(Optional.ofNullable(token).filter(SavedTokenVO::isResult).orElse(null))
				.build();
		
		IpnRequest ipnRequest = new IpnRequest();
		BeanWrapper srcWrapper = new BeanWrapperImpl(originIpnRequest);
        BeanWrapper tgtWrapper = new BeanWrapperImpl(ipnRequest);
        Arrays.stream(ipnBodyRequestFields).forEach(propertyName -> tgtWrapper.setPropertyValue(propertyName, srcWrapper.getPropertyValue(propertyName)));
        
		String requestData = mapper.writeValueAsString(ipnRequest);
		// @formatter:on

		String signature = getAuthenticator().generateResponseSignature(requestData);

		HttpEntity<String> requestEntity = new HttpEntity<>(requestData, generateHeaders(signature));

		logger.info("[{}]: Ipn Request Url  : {}", config.getChannel(), url);
		logger.info("[{}]: Ipn Request Headers : \n{}", config.getChannel(),
				requestEntity.getHeaders().entrySet().stream()
						.map(e -> e.getKey() + " : " + e.getValue().stream().collect(Collectors.joining(",")))
						.collect(Collectors.joining("\n")));
		logger.info("[{}]: Ipn Request Body : {}", config.getChannel(), requestData);

		String response = null;

		try {
			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity,
					String.class);
			response = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			response = e.getResponseBodyAsString();
			logger.error(e.getMessage(), e);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}

		logger.info("[{}]: Ipn Response Body : {}", config.getChannel(), response);
	}

	@Override
	public void doPushNotify(String errorCode, String errorMessage) throws Exception {
		// TODO Auto-generated method stub
	}

	@Override
	public boolean isEnableFreeMinAmountNapas() {
		return config.isEnableFreeMinAmountNapas();
	}

	@Override
	public boolean isAdmin() {
		return false;
	}

	// --------------- CUSTOM ENABLEMENT ---------------
	protected HttpHeaders generateHeaders(String signature) {
		HttpHeaders headers = new HttpHeaders();
		headers.set("traceId", tracer.currentSpan().context().traceIdString());
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.set("signature", signature);
		return headers;
	}

	// ---------------------- UTIL ----------------------

	protected <E, R, T> T request(HttpMethod httpMethod, HttpHeaders headers, Class<E> requestType, R requestObj,
			Class<T> responseType, String url, boolean enableLog) throws JsonProcessingException {
		LoggingInterceptor interceptor = new LoggingInterceptor(requestType, responseType, enableLog);

		List<ClientHttpRequestInterceptor> interceptors = restTemplate.getInterceptors();

		if (CollectionUtils.isEmpty(interceptors)) {
			interceptors = new ArrayList<>();
		}

		interceptors.removeIf(i -> i instanceof LoggingInterceptor);

		interceptors.add(interceptor);
		restTemplate.setInterceptors(interceptors);

		String responseStr = null;
		T response = null;

		HttpEntity<R> requestEntity = new HttpEntity<>(requestObj, headers);

		try {
			ResponseEntity<T> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity, responseType);

			// Get response
			response = responseEntity.getBody();

//            logger.info("{} response: {}", responseType.getSimpleName(), mapper.writeValueAsString(response));

			return response;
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

//        logger.info("{} response: {}", responseType.getSimpleName(), responseStr);

		if (responseStr != null) {
			try {
				response = mapper.readValue(responseStr, responseType);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		return response;
	}

	public void setAuthenticator(ChannelAuthenticator authenticator) {
		AssertUtil.isTrue(authenticator != null);
		this.authenticator = authenticator;
	}

	public void setConfig(Merchant config) {
		AssertUtil.isTrue(config != null);
		this.config = config;
	}

	public void setCorePromotion(CorePromotion corePromotion) {
		this.corePromotion = corePromotion;
	}

	public void setIpnBodyRequestFields(String[] ipnBodyRequestFields) {
		this.ipnBodyRequestFields = ipnBodyRequestFields;
	}
	
}
