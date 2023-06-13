package vn.paytech.provider.gateway.client;

import java.security.NoSuchAlgorithmException;
import java.util.Map;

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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.JConstants;
import vn.paytech.provider.gateway.common.JConstants.EMoneyConst;
import vn.paytech.provider.gateway.io.emoney.QRCodeEMoneyRequest;
import vn.paytech.provider.gateway.io.emoney.QRCodeEMoneyResponse;
import vn.paytech.provider.gateway.utils.CryptoSecurity;
import vn.paytech.provider.gateway.utils.DateUtils;
import vn.paytech.provider.gateway.utils.Utils;

@Slf4j
@Component
@Scope("prototype")
public class EMoneyServiceClient extends BaseServiceClient {
	
	@PostConstruct
	public void init() {
		if(Utils.isNotProduct(env)) {
//			emoneyBaseUrl = "http://172.16.1.177:6768";
		}
	}

	public EMoneyServiceClient(RestTemplate restTemplate, Environment env, ObjectMapper mapper) {
        super(restTemplate, env, mapper);
    }
	
	public QRCodeEMoneyResponse requestQRCodeVA(String requestId, String mappingId, Long amount, String issuerId, String memo, String fullName, String email, String phoneNumber, String idNo, int qrCodeExpiryTime) throws NoSuchAlgorithmException {
		QRCodeEMoneyResponse response = null;
		String responseStr = null;
		
		try {
			String url = emoneyBaseUrl;
			
			log.info("qrCodeRequest2EMoney url: " + url);
			
			HttpHeaders headers = new HttpHeaders();
			headers.add("requestId", requestId);
			headers.add("accountId", emoneyAccountId);
			headers.add("partnerId", emoneyPartnerId);
			String requestTime = DateUtils.toNow();
			headers.add("requestTime", requestTime);
			
			CryptoSecurity cryptUtils = new CryptoSecurity("QRCodeKey/private-key.pem", null);
			
			String signature = cryptUtils.GetSignature256(emoneyPartnerId + emoneyAccountId + requestId + requestTime);
			log.info("signature: {}", signature);
			headers.add("signature", signature);
			
			log.info("headers: {}" , headers);
			
			String beginAt = DateUtils.toNow();
			String endAt = DateUtils.formatDate(DateUtils.addMinutes(qrCodeExpiryTime), JConstants.yyyyMMddHHmmss);
			QRCodeEMoneyRequest qrCodeRequest2EMoney = new QRCodeEMoneyRequest(EMoneyConst.FUNCTION_REGISTER_VA_QRCODE.value, mappingId, EMoneyConst.VA_QRCODE_TYPE_ONCE_LIMIT_TIME.value, amount, issuerId, memo, fullName, email, phoneNumber, idNo, beginAt, endAt);
			
			MultiValueMap<String, String> request = qrCodeRequest2EMoney.convertToMultiValueMap();
			
			log.info("qrCodeRequest2EMoney: {}", mapper.writeValueAsString(request));
			
			HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<MultiValueMap<String, String>>(request, headers);
        	
        	log.info("headers: {}" , headers);
        	        	
            ResponseEntity<QRCodeEMoneyResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity, QRCodeEMoneyResponse.class);

            // get response
            response = responseEntity.getBody();
            
            log.info("QRCodeEMoneyResponse: {}", mapper.writeValueAsString(response));
            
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
        
        log.info("QRCodeEMoneyResponse: " + responseStr);
        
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
	
	public QRCodeEMoneyResponse inquiryQRCodeVA(String requestId, String mappingId) throws NoSuchAlgorithmException {
		QRCodeEMoneyResponse response = null;
		String responseStr = null;
		
		try {
			String url = emoneyBaseUrl;
			
			log.info("inquiryQRCodeVA url: " + url);
			
			HttpHeaders headers = new HttpHeaders();
			headers.add("requestId", requestId);
			headers.add("accountId", emoneyAccountId);
			headers.add("partnerId", emoneyPartnerId);
			String requestTime = DateUtils.toNow();
			headers.add("requestTime", requestTime);
			
			CryptoSecurity cryptUtils = new CryptoSecurity("QRCodeKey/private-key.pem", null);
			
			String signature = cryptUtils.GetSignature256(emoneyPartnerId + emoneyAccountId + requestId + requestTime);
			log.info("signature: {}", signature);
			headers.add("signature", signature);
			
			log.info("headers: {}" , headers);
			
			QRCodeEMoneyRequest qrCodeRequest2EMoney = new QRCodeEMoneyRequest(EMoneyConst.FUNCTION_INQUIRY_VA_QRCODE.value, mappingId, null, null, null, null, null, null, null, null, null, null);
			
			MultiValueMap<String, String> request = qrCodeRequest2EMoney.convertToMultiValueMap();
			
			log.info("InquiryQRCodeEMoneyResponse: {}", mapper.writeValueAsString(request));
			
			HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<MultiValueMap<String, String>>(request, headers);
        	
        	log.info("headers: {}" , headers);
        	        	
            ResponseEntity<QRCodeEMoneyResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity, QRCodeEMoneyResponse.class);

            // get response
            response = responseEntity.getBody();
            
            log.info("InquiryQRCodeEMoneyResponse: {}", mapper.writeValueAsString(response));
            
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
        
        log.info("InquiryQRCodeEMoneyResponse: " + responseStr);
        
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
