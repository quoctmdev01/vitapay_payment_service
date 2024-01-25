package vn.paytech.payment.channel;

import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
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

import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.config.LoggingInterceptor;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.io.token.SavedTokenVO;
import vn.paytech.payment.service.I18nService;

@Getter
@Setter
@Component
@Scope("prototype")
public abstract class CoreChannel {
	private static final Logger log = LoggerFactory.getLogger(CoreChannel.class);

	@Autowired
	protected ObjectMapper mapper;

	@Autowired
	RestTemplate restTemplate;

	@Autowired
	I18nService i18n;

	Transaction transaction;

	Order order;

	protected SavedTokenVO token;

	public CoreChannel() {

	}

	public void doApprove() throws JsonProcessingException, NoSuchAlgorithmException {
		approve();
	}
	
	public void doIpn() throws Exception {
		ipn();
	}

	public void doPushNotify(String errorCode, String errorMessage)
			throws JsonProcessingException, NoSuchAlgorithmException {
		pushNotify(errorCode, errorMessage);
	}

	public abstract void pushNotify(String errorCode, String errorMessage)
			throws JsonProcessingException, NoSuchAlgorithmException;

	public abstract void approve() throws JsonProcessingException, NoSuchAlgorithmException;
	
	public abstract void ipn() throws Exception;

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

//            log.info("{} response: {}", responseType.getSimpleName(), mapper.writeValueAsString(response));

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

//        log.info("{} response: {}", responseType.getSimpleName(), responseStr);

		if (responseStr != null) {
			try {
				response = mapper.readValue(responseStr, responseType);
			} catch (JsonProcessingException e) {
				response = null;
				log.error(e.getMessage(), e);
			}
		}

		return response;
	}

	public String getName() {
		return this.getClass().getSimpleName();
	}

	/**
	 * Cho phép redirect về return / back url khi approve payment.
	 * 
	 * @return boolean (Default : FALSE)
	 */
	public boolean isEnableRedirect() {
		return false;
	}

}
