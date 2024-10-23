package vn.paytech.payment.client;

import java.util.LinkedHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import vn.paytech.payment.io.notification.NotificationRequest;
import vn.paytech.payment.io.notification.NotificationTelegramMessage;

@Component
@RequiredArgsConstructor
public class NotificationServiceClient {

	private static final Logger logger = LoggerFactory.getLogger(NotificationServiceClient.class);

	protected final RestTemplate restTemplate;
	protected final ObjectMapper mapper;

	@Value("${notification-service.api.baseUrl}")
	private String baseUrl;

	@SneakyThrows
	public void pushNotify(NotificationRequest request) {
		// @formatter:off
		String url = baseUrl + "/api/v1/send-notification";
		try {
			logger.info("[{}]: Notification Request Url  : {}", "Notification", url);
			logger.info("[{}]: Notification Request Body : {}", "Notification", mapper.writeValueAsString(request));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		String responseStr = null;
		try {
			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(request, headers), String.class);
			responseStr = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e ) {
			responseStr = e.getResponseBodyAsString();
			logger.error(e.getMessage(), e);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		logger.info("[{}]: Notification Response Body : {}", "Notification", responseStr);
		// @formatter:on
	}
	
	public void sendTelegramMessage(String botId, String chatId, String threadId, String text) {
		sendTelegramMessage(NotificationTelegramMessage.builder().botID(botId).chatID(chatId).threadID(threadId).parseMode("Markdown").text(text).build());
	}
	
	public void sendTelegramMessage(NotificationTelegramMessage request) {
		@SuppressWarnings("rawtypes")
		ResponseEntity<LinkedHashMap> response = null;
		response = restTemplate.postForEntity(baseUrl + "/api/v2/send-telegram-message", request, LinkedHashMap.class);
		if (!response.getBody().get("status").equals(0)) {
			logger.warn("Gửi telegram message thất bại, sending status = {}, description = {}", response.getBody().get("status"), response.getBody().get("message"));
		}
	}

}
