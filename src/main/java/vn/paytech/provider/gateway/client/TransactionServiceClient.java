package vn.paytech.provider.gateway.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.JConstants.TransactionStatus;
import vn.paytech.provider.gateway.entity.Transaction;
import vn.paytech.provider.gateway.io.QRCodeRequest;
import vn.paytech.provider.gateway.io.TransactionCreateRequest;
import vn.paytech.provider.gateway.io.TransactionCreateResponse;
import vn.paytech.provider.gateway.io.TransactionRequest;
import vn.paytech.provider.gateway.utils.CryptoSecurity;

@Slf4j
@Component
@Scope("prototype")
public class TransactionServiceClient extends BaseServiceClient {
	
	@Value("${transaction-service.api.baseUrl}")
	private String transactionServiceBaseUrl;
	
	public TransactionServiceClient(RestTemplate restTemplate, Environment env, ObjectMapper mapper) {
		super(restTemplate, env, mapper);
	}

	public TransactionCreateResponse create(QRCodeRequest request, Long fromUser, Long toUser, Long amount, Long fee) {
		TransactionCreateResponse responseCreateTransaction = null;
		String responseCreateTransactionStr = "";
		try {
			/**
			 * for test
			 */
			
			TransactionStatus status = TransactionStatus.CREATED;
			TransactionCreateRequest requestCreateTransaction = new TransactionCreateRequest(request.getBankCode(), fromUser, toUser, amount, fee, status);
			
			log.info("requestCreateTransaction: {}", mapper.writeValueAsString(requestCreateTransaction));
			
			String url = transactionServiceBaseUrl + "/api/v1/create";
			
			log.info("requestCreateTransaction url: {}", url);
			
			CryptoSecurity cryptUtils = new CryptoSecurity("QRCodeKey/private-key.pem", null);
			
			String signature = cryptUtils.GetSignature256(requestCreateTransaction.generateSignature());
			
			log.info("signature: {}", signature);
			
			requestCreateTransaction.setSignature(signature);
			
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			headers.add("channel", "PAYMENT_SERVICE");
			headers.add("traceId", "123123");
			headers.add("saveTrace", "false");
						
        	HttpEntity<TransactionCreateRequest> requestEntity = new HttpEntity<>(requestCreateTransaction, headers);
        	        	
            ResponseEntity<TransactionCreateResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity, TransactionCreateResponse.class);

            // get response
            responseCreateTransaction = responseEntity.getBody();
            
            log.info("responseCreateTransaction: {}", mapper.writeValueAsString(responseCreateTransaction));
            
            return responseCreateTransaction;
        } catch (HttpClientErrorException e) {
        	responseCreateTransactionStr = e.getResponseBodyAsString();
            // Handle HTTP client error
            log.error("HTTP client error: {}", e.getMessage());
        } catch (HttpServerErrorException e) {
        	responseCreateTransactionStr = e.getResponseBodyAsString();
            // Handle HTTP server error
            log.error("HTTP server error: {}", e.getMessage());
        } catch (ResourceAccessException e) {
            // Handle resource access error
        	responseCreateTransaction = null;
            log.error("Resource access error: {}", e.getMessage());
        } catch (HttpMessageNotReadableException e) {
            // Handle message not readable error
        	responseCreateTransaction = null;
            log.error("Message not readable error: {}", e.getMessage());
        } catch (Exception e) {
        	responseCreateTransaction = null;
            // Handle error
            log.error(e.getMessage(), e);
        }
        
        log.info("responseCreateTransaction response: " + responseCreateTransactionStr);
        
        if(responseCreateTransactionStr != null) {
        	try {
        		responseCreateTransaction = mapper.readValue(responseCreateTransactionStr, TransactionCreateResponse.class);
			} catch (JsonProcessingException e) {
				responseCreateTransaction = null;
				log.error(e.getMessage(), e);
			}
        }
        
        return responseCreateTransaction;
	}
	
}
