package vn.paytech.payment.client;

import org.apache.commons.codec.digest.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.io.client.wallet.RefundRecordRequest;

@Component
@RequiredArgsConstructor
public class VcmsServiceClient {

	private static final Logger logger = LoggerFactory.getLogger(VcmsServiceClient.class);

	private final RestTemplate restTemplate;
	private final ObjectMapper mapper;

	@Value("${vcms-service.api.baseUrl}")
	private String baseUrl;

	@Value("${vcms-service.api.secretKey}")
	private String secretKey;

	public void refundRecord(String requestId, String transactionId, long amount) {
		String url = String.format("%s/api/wallet-schema/transaction/refund/record", baseUrl);
		String checksum = DigestUtils.md5Hex(requestId + transactionId + amount + secretKey);
		RefundRecordRequest requestData = new RefundRecordRequest(requestId, transactionId, amount, checksum);
		HttpEntity<RefundRecordRequest> requestEntity = new HttpEntity<RefundRecordRequest>(requestData,
				new HttpHeaders());

		try {
			logger.info("[{}]: Refund Record Request Url  : {}", "VCMS", url);
			logger.info("[{}]: Refund Record Request Body : {}", "VCMS", mapper.writeValueAsString(requestData));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		String responseStr = null;

		try {
			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity,
					String.class);
			responseStr = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			logger.error(e.getMessage(), e);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}

		logger.info("[{}]: Authorization Response Body : {}", "VCMS", responseStr);
	}

}
