package vn.paytech.provider.gateway.client;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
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
import vn.paytech.provider.gateway.io.QRCodeEMoneyRequest;
import vn.paytech.provider.gateway.io.QRCodeEMoneyResponse;
import vn.paytech.provider.gateway.utils.CryptoSecurity;
import vn.paytech.provider.gateway.utils.Utils;

@Slf4j
@Component
@Scope("prototype")
public class EMoneyServiceClient extends BaseServiceClient {
	
	@PostConstruct
	public void init() {
		if(Utils.isNotProduct(env)) {
			emoneyBaseUrl = "http://172.16.1.177:6768";
		}
	}

	public EMoneyServiceClient(RestTemplate restTemplate, Environment env, ObjectMapper mapper) {
        super(restTemplate, env, mapper);
    }
	
	public QRCodeEMoneyResponse requestQRCodeVA() {
		QRCodeEMoneyResponse response = null;
		String responseStr = null;
		
		try {
			/**
			 * for test
			 */
			String bankId = "123";
			String accountId = "345";
			Long amount = 10000L;
			String message = "hello";
			String guid = "A000000727";
			String serviceCode = "QRIBFTTA";
			String transactionCurrency = "VND";
			String countryCode = "VN";
			String barCodeFormat = "QR_CODE";
			String width = "512";
			String height = "512";
			
			QRCodeEMoneyRequest qrCodeRequest2EMoney = new QRCodeEMoneyRequest(bankId, accountId, amount, message, guid, serviceCode, transactionCurrency, countryCode, barCodeFormat, width, height);
			
			log.info("qrCodeRequest2EMoney: " + mapper.writeValueAsString(qrCodeRequest2EMoney));
			
			String qrCodeRequest2EMoneyQueryString = qrCodeRequest2EMoney.toQueryString();
			
			log.info("qrCodeRequest2EMoney query string: " + qrCodeRequest2EMoneyQueryString);
			
			String url = emoneyBaseUrl + "/api/v1/qr/base64?" + qrCodeRequest2EMoneyQueryString;
			
			log.info("qrCodeRequest2EMoney url: " + url);
			
			CryptoSecurity cryptUtils = new CryptoSecurity("QRCodeKey/private-key.pem", null);
			
			String signature = cryptUtils.GetSignature256(qrCodeRequest2EMoneyQueryString);
			
			log.info("signature: " + signature);
			
			HttpHeaders headers = new HttpHeaders();
			headers.add("Signature", signature);
						
        	HttpEntity<QRCodeEMoneyRequest> requestEntity = new HttpEntity<>(headers);
        	
        	log.info("headers: {}" , headers);
        	        	
            ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.GET, requestEntity, String.class);

            // get response
            response = new QRCodeEMoneyResponse(responseEntity.getBody());
            
            log.info("QRCodeEMoneyResponse: " + mapper.writeValueAsString(response));
            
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
        
        log.info("doPayment response: " + responseStr);
        
        if(responseStr != null) {
        	try {
        		response = mapper.readValue(responseStr, QRCodeEMoneyResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				log.error(e.getMessage(), e);
			}
        }
        
        return response;
	}
}
