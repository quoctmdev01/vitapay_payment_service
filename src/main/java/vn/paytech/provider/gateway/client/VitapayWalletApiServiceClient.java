package vn.paytech.provider.gateway.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.entity.Payment;
import vn.paytech.provider.gateway.io.TransactionCreateRequest;
import vn.paytech.provider.gateway.io.vitapay.ApprovePaymentRequest;
import vn.paytech.provider.gateway.io.vitapay.ApprovePaymentResponse;
import vn.paytech.provider.gateway.io.vitapay.OrderVO;
import vn.paytech.provider.gateway.io.vitapay.PaymentVO;

@Slf4j
@Component
@Scope("prototype")
public class VitapayWalletApiServiceClient extends BaseServiceClient {
	
	@Value("${vitapay-wallet-service.api.baseUrl}")
	private String vitapayServiceBaseUrl;
	
	public VitapayWalletApiServiceClient(RestTemplate restTemplate, Environment env, ObjectMapper mapper) {
		super(restTemplate, env, mapper);
	}
	
	public ApprovePaymentResponse approvePayment(Payment payment) {
		ApprovePaymentResponse response = null;
		String responseStr = "";
		
		try {
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			
			PaymentVO request = payment.getVO();
			
			log.info("request approve payment: {}", mapper.writeValueAsString(request));
			
			HttpEntity<PaymentVO> requestEntity = new HttpEntity<>(request, headers);
			
			String url = vitapayServiceBaseUrl + "/wallet-api/v1/card/approve";
			
			ResponseEntity<ApprovePaymentResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity, ApprovePaymentResponse.class);
			
			response = responseEntity.getBody();
			
			log.info("response approve payment: {}", mapper.writeValueAsString(response));
			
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
		
		log.info("response approve payment: {}", responseStr);
        
        if(responseStr != null) {
        	try {
        		response = mapper.readValue(responseStr, ApprovePaymentResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				log.error(e.getMessage(), e);
			}
        }
        
        return response;
	}

}
