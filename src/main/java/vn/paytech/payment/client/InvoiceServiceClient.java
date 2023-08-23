package vn.paytech.payment.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.io.Rest;
import vn.paytech.payment.io.invoice.RevertRequest;

@Component
public class InvoiceServiceClient extends BaseServiceClient {

	private static final Logger logger = LoggerFactory.getLogger(InvoiceServiceClient.class);

	@Autowired
	@Value("${invoice-service.api.baseUrl}")
	private String baseUrl;

	public InvoiceServiceClient(RestTemplate restTemplate, Environment env, ObjectMapper mapper) {
		super(restTemplate, env, mapper);
	}

	public Rest<?> revertInvoice(String invoiceId) {
		Rest<?> response = null;
		String responseStr = null;

		try {
			HttpEntity<RevertRequest> requestEntity = new HttpEntity<>(new RevertRequest(invoiceId));
			String url = baseUrl + "/api/v1/revert";
			response = restTemplate.postForObject(url, requestEntity, Rest.class);
			logger.info("Invoice service revert response : {}", response);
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
				logger.info("response revert invoice : {}", responseStr);
				response = mapper.readValue(responseStr, Rest.class);
			} catch (JsonProcessingException e) {
				response = null;
				logger.error(e.getMessage(), e);
			}
		}
		
		return response;
	}

}
