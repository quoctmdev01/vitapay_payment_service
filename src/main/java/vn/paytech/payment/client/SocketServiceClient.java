package vn.paytech.payment.client;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.apache.commons.codec.digest.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.io.Rest;
import vn.paytech.payment.io.socket.RedirectRequest;
import vn.paytech.payment.io.socket.RedirectRequestData;
import vn.paytech.payment.utils.CommonUtils;

@Component
public class SocketServiceClient extends BaseServiceClient {

	private static final Logger logger = LoggerFactory.getLogger(SocketServiceClient.class);

	@Value("${socket-service.api.baseUrl}")
	private String baseUrl;

	@Value("${socket-service.channel}")
	private String channel;

	@Value("${socket-service.redirectUrl}")
	private String redirectUrl;

	@Value("${socket-service.redirectBufferUrl}")
	private String redirectBufferUrl;

	@Value("${socket-service.checksum.key}")
	private String key;

	@Value("${socket-service.secret-key}")
	private String secretKey;

	@Value("${socket-service.path.prefix:VITAPAY_WEBVIEW}")
	private String pathPrefix;

	@Value("${socket-service.v2.redirectUrl}")
	private String redirectUrlV2;

	@Value("${socket-service.v2.redirectBufferUrl}")
	private String redirectBufferUrlV2;

	@Value("${socket-service.v2.channel}")
	private String[] channelV2;

	@Value("${socket-service.v3.redirectUrl}")
	private String redirectUrlV3;

	@Value("${socket-service.v3.redirectBufferUrl}")
	private String redirectBufferUrlV3;

	private Set<String> channelV2Set;

	public SocketServiceClient(RestTemplate restTemplate, Environment env, ObjectMapper mapper) {
		super(restTemplate, env, mapper);
	}

	@PostConstruct
	protected void init() {
		// @formatter:off
		channelV2Set = Optional.ofNullable(channelV2)
				.map(Arrays::stream)
				.map(s -> s.collect(Collectors.toSet()))
				.orElse(Collections.emptySet());
		// @formatter:on
	}

	// --------------- REDIRECT ---------------
	// @formatter:off
	public Rest<?> redirectUser(CoreChannel coreChannel, PaymentResultCode resultCode, String message) {
		return redirectUser(coreChannel, resultCode, message, false);
	}
	
	public Rest<?> redirectUser(CoreChannel coreChannel, PaymentResultCode resultCode, String message, boolean forceMessage) {
		return redirectUser(
				Optional.ofNullable(coreChannel).filter(c -> c.getConfig().isEnablePostPaymentRedirect())
						.map(CoreChannel::getOrder)
						.map(order -> {
							return Optional.ofNullable(coreChannel)
								.map(CoreChannel::getTransaction)
								.map(Transaction::getMethod)
								.filter(Method.INTERNATIONAL_CARD.name()::equals)
								.map(m -> {
									return generateRedirectUrl(getRedirectBufferUrl(coreChannel), resultCode, message, coreChannel.getOrder(), coreChannel.getTransaction().getId(), Optional.ofNullable(coreChannel).map(CoreChannel::getPayment).map(Payment::getAmount).orElse(coreChannel.getTransaction().getAmount() + Optional.ofNullable(coreChannel.getTransaction()).map(Transaction::getFee).orElse(0l)), coreChannel.getTransaction().getMethod(), forceMessage);
								}).orElse(resultCode == PaymentResultCode.OK ? order.getReturnUrl() : order.getBackUrl());
						})
						.orElse(
							generateRedirectUrl(getRedirectUrl(coreChannel), resultCode, message, coreChannel.getOrder(), coreChannel.getTransaction().getId(), Optional.ofNullable(coreChannel).map(CoreChannel::getPayment).map(Payment::getAmount).orElse(coreChannel.getTransaction().getAmount() + Optional.ofNullable(coreChannel.getTransaction()).map(Transaction::getFee).orElse(0l)), coreChannel.getTransaction().getMethod(), forceMessage)
						),
				coreChannel.getOrder());
	}
	// @formatter:on

	protected Rest<?> redirectUser(String destinationUrl, Order order) {
		Rest<?> response = null;
		String responseStr = null;

		String target = String.format("%s_%s_%s", "VITAPAY_WEBVIEW", order.getChannel(), order.getId());
		String requestId = CommonUtils.getNumericUUID();
		String signature = generateChecksum(channel + target + requestId + secretKey);

		HttpHeaders headers = new HttpHeaders();
		headers.add("requestId", requestId);
		headers.add("channel", channel);
		headers.add("signature", signature);
		HttpEntity<RedirectRequest> requestEntity = new HttpEntity<>(
				new RedirectRequest("REDIRECT", new RedirectRequestData(order, destinationUrl)), headers);

		String url = String.format("%s/v1/socket/send-message/%s", baseUrl, target);

		try {
			logger.info("{}: Redirect Request id : {}", "[Socket Service]", requestId);
			logger.info("{}: Redirect Request url : {}", "[Socket Service]", url);
			logger.info("{}: Redirect Request Body : {}", "[Socket Service]",
					mapper.writeValueAsString(requestEntity.getBody()));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		try {
			response = restTemplate.postForObject(url, requestEntity, Rest.class);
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
				logger.info("[Socket Service]: Redirect Response Body : {}", responseStr);
				response = mapper.readValue(responseStr, Rest.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}

		try {
			logger.info("{}: Redirect Response Body : {}", "[Socket Service]", mapper.writeValueAsString(response));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		return response;
	}

	// --------------- GENERATE URL ---------------

	// @formatter:off
	public String generateRedirectUrl(CoreChannel coreChannel, PaymentResultCode resultCode, String message) {
		return generateRedirectUrl(coreChannel, resultCode, message, false);
	}
	
	public String generateRedirectUrl(CoreChannel coreChannel, PaymentResultCode resultCode, String message, boolean forceMessage) {
		return Optional.ofNullable(coreChannel)
					.filter(c -> c.getConfig().isEnablePostPaymentRedirect())
					.map(CoreChannel::getOrder)
					.map(order -> {
						return Optional.ofNullable(coreChannel)
							.map(CoreChannel::getTransaction)
							.map(Transaction::getMethod)
							.filter(Method.INTERNATIONAL_CARD.name()::equals)
							.map(m -> {
								return generateRedirectUrl(getRedirectBufferUrl(coreChannel), resultCode, message, coreChannel.getOrder(), coreChannel.getTransaction().getId(), Optional.ofNullable(coreChannel).map(CoreChannel::getPayment).map(Payment::getAmount).orElse(coreChannel.getTransaction().getAmount() + Optional.ofNullable(coreChannel.getTransaction()).map(Transaction::getFee).orElse(0l)), coreChannel.getTransaction().getMethod(), forceMessage);
							}).orElse(resultCode == PaymentResultCode.OK ? order.getReturnUrl() : order.getBackUrl());
					})
					.orElse(
							generateRedirectUrl(getRedirectUrl(coreChannel), resultCode, message, coreChannel.getOrder(), coreChannel.getTransaction().getId(), Optional.ofNullable(coreChannel).map(CoreChannel::getPayment).map(Payment::getAmount).orElse(coreChannel.getTransaction().getAmount() + Optional.ofNullable(coreChannel.getTransaction()).map(Transaction::getFee).orElse(0l)), coreChannel.getTransaction().getMethod(), forceMessage)
					);
	}

	protected String generateRedirectUrl(String url, PaymentResultCode resultCode, String message, Order order, String transactionId, long amount, String method, boolean forceMessage) {
		return UriComponentsBuilder.fromHttpUrl(url)
				.queryParam("code", resultCode.getCode())
				.queryParam("message", message)
				.queryParam("transaction_id", transactionId)
				.queryParam("order_id", order.getId())
				.queryParam("transaction_amount", amount)
				.queryParam("payment_method", method)
				.queryParam("returnUrl", order.getReturnUrl())
				.queryParam("backUrl", order.getBackUrl())
				.queryParam("force_message", forceMessage)
				.queryParam("checksum", generateChecksum(
							String.format("code=%s_message=%s_transaction_id=%s_order_id=%s_transaction_amount=%s_payment_method=%s_returnUrl=%s_backUrl=%s_force_message=%s_key=%s", 
								resultCode.getCode(),
								message,
								transactionId,
								order.getId(),
								amount,
								method,
								order.getReturnUrl(),
								order.getBackUrl(),
								forceMessage,
								key
							))
				)
				.toUriString();
	}
	// @formatter:on

	private String generateChecksum(String data) {
		return DigestUtils.md5Hex(data);
	}

	protected String getRedirectUrl(CoreChannel coreChannel) {
		if (StringUtils.hasText(coreChannel.getConfig().getMerchantConfig())
				&& coreChannel.getConfig().getMerchantConfig().equals("NEW")) {
			return redirectUrlV3;
		}
		return Optional.ofNullable(coreChannel).map(CoreChannel::getConfig).map(Merchant::getChannel)
				.filter(channelV2Set::contains).map(s -> redirectUrlV2).orElse(redirectUrl);
	}

	protected String getRedirectBufferUrl(CoreChannel coreChannel) {
		if (StringUtils.hasText(coreChannel.getConfig().getMerchantConfig())
				&& coreChannel.getConfig().getMerchantConfig().equals("NEW")) {
			return redirectBufferUrlV3;
		}
		return Optional.ofNullable(coreChannel).map(CoreChannel::getConfig).map(Merchant::getChannel)
				.filter(channelV2Set::contains).map(s -> redirectBufferUrlV2).orElse(redirectBufferUrl);
	}

}