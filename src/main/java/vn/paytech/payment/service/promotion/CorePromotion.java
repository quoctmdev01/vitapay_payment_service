package vn.paytech.payment.service.promotion;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import brave.Tracer;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.MerchantCode;
import vn.paytech.payment.entity.Discount;
import vn.paytech.payment.entity.DiscountConfig;
import vn.paytech.payment.entity.DiscountLocked;
import vn.paytech.payment.entity.DiscountValidate;
import vn.paytech.payment.entity.Promotion;
import vn.paytech.payment.entity.Routing;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.ResponseWrapper;
import vn.paytech.payment.io.TransactionBean;
import vn.paytech.payment.io.promotion.PromotionVO;
import vn.paytech.payment.service.DiscountLockedService;
import vn.paytech.payment.service.DiscountService;
import vn.paytech.payment.service.DiscountValidateService;
import vn.paytech.payment.service.PromotionService;
import vn.paytech.payment.service.RoutingService;
import vn.paytech.payment.utils.Utils;

@Getter
@Setter
@Component
@Scope("prototype")
public abstract class CorePromotion {
	static Logger log = LoggerFactory.getLogger(CorePromotion.class);

	@Autowired
	protected ObjectMapper mapper;

	@Autowired
	protected RestTemplate restTemplate;

	@Autowired
	private DiscountLockedService voucherLockedService;

	@Autowired
	protected DiscountService discountService;

	@Autowired
	protected DiscountValidateService discountValidateService;

	@Autowired
	protected Environment env;

	@Autowired
	protected Tracer tracer;

	@Autowired
	protected PromotionService promotionService;

	@Autowired
	protected RoutingService routingService;

	public List<PromotionVO> promotions;
	public TransactionBean bean;
	public int retryUnlockNum;
	public int retryRevertNum;
	public boolean repay;
	
	public abstract long calculatePromotionAmount();

	public abstract void check() throws JsonProcessingException, IOException, GeneralSecurityException;

	public abstract void lock();

	public abstract void approve() throws JsonProcessingException, IOException, GeneralSecurityException;

	public abstract void unlock() throws JsonProcessingException, IOException, GeneralSecurityException;

	protected abstract void revert() throws JsonProcessingException, IOException, GeneralSecurityException;

	public abstract void checkAndLock() throws JsonProcessingException, IOException, GeneralSecurityException;

	private void init() {
		if (promotions == null) {
			promotions = new ArrayList<PromotionVO>();
			promotions = bean.getPromotions();
		}
	}

	private void flush() {
		List<Promotion> promotions = promotionService.findByOrderId(bean.getOrder().getId());
		if (!promotions.isEmpty()) {
			promotionService.moveDataToHistory(promotions);
		}
	}

	public void doApprove() throws IOException, GeneralSecurityException {
		init();
		validate();
		updateBalance();
		approve();
		save();
	}

	public void doUnlock() throws JsonProcessingException, IOException, GeneralSecurityException {
		init();
		unlock();
		save();
	}

	public void doRevert() throws JsonProcessingException, IOException, GeneralSecurityException {
		init();
		revert();
		save();
	}

	public void save() {
		for (PromotionVO promotionVO : promotions) {
			Promotion promotion = promotionService.findByOrderIdAndCode(promotionVO.getOrderId(),
					promotionVO.getCode());
			if (promotion != null) {
				promotion.setAmount(promotionVO.getAmount());
				promotion.setCreatedBy(promotionVO.getCreatedBy());
				promotion.setCreatedFor(promotionVO.getCreatedFor());
				promotion.setDescribe(promotionVO.getDescribe());
				;
				promotion.setName(promotionVO.getName());
//				promotion.setFromDate(promotionVO.getFromDate());
				promotion.setEndDate(promotionVO.getEndDate());
				promotion.setSerial(promotionVO.getSerial());
				promotion.setRawStatus(promotionVO.getRawStatus());
				promotion.setStatus(promotionVO.getStatus());
				promotion.setReason(promotionVO.getReason());
				promotionService.save(promotion);
			} else {
				promotion = new Promotion(promotionVO);
				promotionService.save(promotion);
			}
		}
	}

	private void insertToDiscountLocked() {
		// insert vào bảng lock voucher
		for (PromotionVO promotion : promotions) {
			DiscountLocked item = new DiscountLocked();
			item.setOrderId(bean.getOrder().getId());
			item.setCode(promotion.getCode());
			item.setAmount(promotion.getAmount());
			item.setStatus("LOCKED");
			voucherLockedService.save(item);
		}
	}

	public void validate() {
		// validate new: promotions
		for (PromotionVO promotion : promotions) {
			List<Promotion> promotions = promotionService.findByCodeAndStatus(promotion.getCode(), "APPROVED");
			if (!promotions.isEmpty()) {
				throw new RestException(MerchantCode.GIFTCODE_NOT_VALID,
						"Mã voucher không hợp lệ, đã sử dụng trước đây!");
			}
		}
		
		// validate old discount
		for (PromotionVO promotion : promotions) {
			List<Discount> discounts = discountService.findByGiftCodeTxnApproved(promotion.getCode());
			if (!discounts.isEmpty()) {
				throw new RestException(MerchantCode.GIFTCODE_NOT_VALID, "Mã voucher không hợp lệ, đã áp trước đây!");
			}
		}

		String customerId = bean.getOrder().getCustomerId().toUpperCase();
		bean.getOrder().setCustomerId(customerId);
		Routing routing = null;
		try {
			routing = routingService.findByRouting(customerId.substring(0, 2));
		} catch (Exception e) {
			log.info(customerId + ", " + e.getMessage(), e);
			throw e;
		}

		String currentDate = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
		DiscountConfig config = discountService.getConfigByMerchantAndDate(bean.getOrder().getChannel(), currentDate);

		String providerName = (routing == null || Utils.isEmpty(routing.getServiceCode()))
				? bean.getOrder().getMerchantName()
				: routing.getServiceCode().toUpperCase();

		String channel = Utils.isNotEmpty(bean.getOrder().getChannel()) ? bean.getOrder().getChannel().toUpperCase()
				: "DEFAULT";

		if (config == null) {
			throw new RestException(MerchantCode.GIFTCODE_NOTFOUND);
		}

		if (config.isMandatoryDeclare()) {
			List<DiscountValidate> discountValidatesTest = discountValidateService
					.getDiscountValidatesByChannelAndStatus(channel, "ACTIVE");

			if (discountValidatesTest.isEmpty()) {
				log.info(
						"Order {} - CustomerId: {} - check voucher error: Không có cấu hình validate voucher cho channel: {}, hoặc không có cấu hình validate voucher nào được ACTIVE cho channel: {}",
						bean.getOrder().getId(), customerId, channel, channel);
				throw new RestException(MerchantCode.GIFTCODE_NOT_VALID, "Mã voucher không hợp lệ");
			}

			List<DiscountValidate> discountValidatesFilterByProviderName = discountValidatesTest.stream()
					.filter(item -> item.getProviderName().equalsIgnoreCase(providerName)).collect(Collectors.toList());

			if (discountValidatesFilterByProviderName.isEmpty()) {
				log.info(
						"Order {} - CustomerId: {} - check voucher error: Không có cấu hình validate voucher cho channel: {}, provider_name: {}, hoặc không có cấu hình validate voucher nào được ACTIVE cho channel: {}, provider_name: {}",
						bean.getOrder().getId(), customerId, channel, providerName, channel, providerName);
				throw new RestException(MerchantCode.GIFTCODE_NOT_VALID, "Mã voucher không hợp lệ");
			}

			List<String> prefixesValid = new ArrayList<>();

			for (DiscountValidate discountValidate : discountValidatesFilterByProviderName) {
				prefixesValid.add(discountValidate.getPrefix());
			}

			boolean allVoucherValid = true;
			for (PromotionVO promotion : promotions) {
				boolean thisVoucherValid = false;
				for (DiscountValidate discountValidate : discountValidatesFilterByProviderName) {
					if (promotion.getCode().startsWith(discountValidate.getPrefix())) {
						thisVoucherValid = true;
					}
				}
				if (!thisVoucherValid) {
					allVoucherValid = false;
					break;
				}
			}

			if (!allVoucherValid) {
				throw new RestException(MerchantCode.GIFTCODE_NOT_VALID, "Mã voucher không hợp lệ");
			}
		} else {
			List<DiscountValidate> discountValidatesTest = discountValidateService
					.getDiscountValidatesByProviderNameAndChannelAndStatus(providerName, channel, "ACTIVE");

			if (!discountValidatesTest.isEmpty()) {
				boolean allPromotionValidPrefix = true;
				for (PromotionVO promotion : promotions) {
					boolean currentPromotionValidPrefix = false;
					for (DiscountValidate discountValidate : discountValidatesTest) {
						if (promotion.getCode().startsWith(discountValidate.getPrefix())) {
							currentPromotionValidPrefix = true;
							break;
						}
					}
					if (!currentPromotionValidPrefix) {
						allPromotionValidPrefix = false;
					}
				}

				if (!allPromotionValidPrefix) {
					throw new RestException(MerchantCode.GIFTCODE_NOT_VALID, "Mã voucher không hợp lệ");
				}
			}

		}

		if (config.getBalance() == 0L) {
			throw new RestException(MerchantCode.GIFTCODE_NOTFOUND);
		}
		Long amount = 0L;
		for (PromotionVO promotionVO : promotions) {
			amount += promotionVO.getAmount();
		}
		if (config.getBalance() < amount) {
			throw new RestException(MerchantCode.GIFTCODE_NOTFOUND);
		}

	}

	public void doCheck() throws IOException, GeneralSecurityException {
		init();
		check();
		validate();
	}

	@Transactional
	public void doCheckAndLock() throws IOException, GeneralSecurityException {
		init();
		validate();
		checkAndLock();
		flush();
		save();
	}

	public void updateBalance() {
		String currentDate = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
		DiscountConfig config = discountService.getConfigByMerchantAndDate(bean.getOrder().getChannel(), currentDate);

		Long amount = 0L;

		for (PromotionVO promotionVO : promotions) {
			amount += promotionVO.getAmount();
		}

		int affected = discountService.updateBalance(-amount, config.getId());
		if (affected < 1) {
			throw new RestException(CommonCode.SYSTEM_ERROR, "Lỗi không xác định!");
		}
	}

	public abstract ClientHttpRequestFactory clientHttpRequestFactory();

	/**
	 * 
	 * @param <E>
	 * @param <R>
	 * @param <T>
	 * @param httpMethod
	 * @param headers
	 * @param requestType
	 * @param requestEntity
	 * @param responseType
	 * @param url
	 * @param enableLog
	 * @return
	 * @throws JsonProcessingException
	 */
	protected <E, R, T> ResponseWrapper<T> requestExtend(HttpMethod httpMethod, HttpHeaders headers,
			Class<E> requestType, HttpEntity<?> requestEntity, Class<T> responseType, String url, boolean enableLog)
			throws JsonProcessingException {
		if (Utils.isNotProduct(env)) {
			restTemplate = new RestTemplate(clientHttpRequestFactory());
		}

		String responseStr = null;
		T responseBody = null;
		HttpHeaders responseHeaders = null;
		int responseStatusCode;
		HttpStatus statusCode = null;

		ResponseEntity<T> responseEntity = null;

		try {
			responseEntity = restTemplate.exchange(url, httpMethod, requestEntity, responseType);

			// Get response
			responseBody = responseEntity.getBody();
			responseHeaders = responseEntity.getHeaders();
			responseStatusCode = responseEntity.getStatusCodeValue();
			statusCode = responseEntity.getStatusCode();

			return new ResponseWrapper<>(responseHeaders, responseStatusCode, responseBody);
		} catch (HttpClientErrorException e) {
			responseHeaders = e.getResponseHeaders();
			responseStatusCode = e.getRawStatusCode();
			statusCode = e.getStatusCode();

			responseStr = e.getResponseBodyAsString();
			// Handle HTTP client error
			log.error("HTTP client error: {}", e.getMessage());
		} catch (HttpServerErrorException e) {
			responseHeaders = e.getResponseHeaders();
			responseStatusCode = e.getRawStatusCode();
			statusCode = e.getStatusCode();

			responseStr = e.getResponseBodyAsString();
			// Handle HTTP server error
			log.error("HTTP server error: {}", e.getMessage());
		} catch (ResourceAccessException e) {
			// Handle resource access error
			responseHeaders = null;
			responseStatusCode = 500;
			statusCode = null;

			responseStr = e.getRootCause().getMessage();
			log.error("Resource access error: {}", e.getMessage());
		} catch (HttpMessageNotReadableException e) {
			// Handle message not readable error
			responseHeaders = null;
			responseStatusCode = 500;
			statusCode = null;

			responseStr = null;
			log.error("Message not readable error: {}", e.getMessage());
		} catch (Exception e) {
			responseHeaders = null;
			responseStatusCode = 500;
			statusCode = null;

			responseStr = null;
			// Handle error
			log.error(e.getMessage(), e);
		}

		if (responseStr != null) {
			try {
				responseBody = mapper.readValue(responseStr, new TypeReference<T>() {
				});
			} catch (JsonProcessingException e) {
				log.error(e.getMessage(), e);
			}
		} else {
			responseBody = null;
			log.error("Provider Response null!");
		}

		return new ResponseWrapper<>(responseHeaders, statusCode, responseStatusCode, responseBody);
	}
}
