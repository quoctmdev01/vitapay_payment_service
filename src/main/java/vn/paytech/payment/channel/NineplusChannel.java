package vn.paytech.payment.channel;

import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;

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

import com.fasterxml.jackson.core.JsonProcessingException;

import vn.paytech.payment.io.ipn.IpnRequest;

@Component
public class NineplusChannel extends CoreChannel {

	private static final Logger logger = LoggerFactory.getLogger(NineplusChannel.class);

	@Value("${nineplus.ipn.endpoint:}")
	private String ipnEndpoint;

	@Override
	public void pushNotify(String errorCode, String errorMessage)
			throws JsonProcessingException, NoSuchAlgorithmException {
	}

	@Override
	public void approve() throws JsonProcessingException, NoSuchAlgorithmException {
	}

	@Override
	public void ipn() throws Exception {
		IpnRequest requestDto = new IpnRequest();
		requestDto.setMerchantCode(order.getChannel());
		requestDto.setTransctionId(transaction.getId());
		requestDto.setOrderId(order.getId());
		requestDto.setAmount(String.valueOf(transaction.getAmount()));
		requestDto.setBillId(order.getBillId());
		requestDto.setRefId(order.getRefId());
		requestDto.setTransactionDatetime(new SimpleDateFormat("yyyyMMddHHmmss").format(transaction.getUpdateDate()));
		requestDto.setErrorCode("000");

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		HttpEntity<IpnRequest> requestEntity = new HttpEntity<IpnRequest>(requestDto, headers);

		try {
			logger.info("[{}]: Ipn Request Url  : {}", "NINEPLUS", ipnEndpoint);
			logger.info("[{}]: Ipn Request Data : {}", "NINEPLUS", mapper.writeValueAsString(requestEntity));
		} catch (JsonProcessingException e) {
			logger.warn("Lỗi khi log json");
			logger.error(e.getMessage(), e);
		}

		String responseStr = null;

		try {
			ResponseEntity<String> responseEntity = restTemplate.exchange(ipnEndpoint, HttpMethod.POST, requestEntity,
					String.class);
			responseStr = responseEntity.getBody();
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			responseStr = e.getResponseBodyAsString();
			logger.error(e.getMessage(), e);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}

		logger.info("[{}]: Ipn Response Body : {}", "NINEPLUS", responseStr);
	}

}
