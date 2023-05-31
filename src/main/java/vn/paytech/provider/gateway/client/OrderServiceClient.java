package vn.paytech.provider.gateway.client;

import java.util.Optional;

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
import vn.paytech.provider.gateway.io.OrderResponse;
import vn.paytech.provider.gateway.common.JCode;
import vn.paytech.provider.gateway.common.JCode.OrderCode;
import vn.paytech.provider.gateway.entity.Order;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.io.OrderRequest;
import vn.paytech.provider.gateway.service.OrderService;
import vn.paytech.provider.gateway.utils.CryptoSecurity;

@Slf4j
@Component
@Scope("prototype")
public class OrderServiceClient extends BaseServiceClient {
	@Value("${order-service.api.baseUrl}")
	private String orderServiceBaseUrl;
	
	@Autowired
	OrderService orderService;
	
	public OrderServiceClient(RestTemplate restTemplate, Environment env, ObjectMapper mapper) {
		super(restTemplate, env, mapper);
	}
	
	public OrderResponse getOrderById(String orderId) {
		OrderResponse response = null;
		String responseStr = "";
		try {
			
			OrderRequest request = new OrderRequest(orderId);
			
			log.info("request get order: {}", mapper.writeValueAsString(request));
			
			String url = orderServiceBaseUrl + "/api/v1/get-order-by-id";
			
			log.info("request get order url: {}", url);
			
			CryptoSecurity cryptUtils = new CryptoSecurity("QRCodeKey/private-key.pem", null);
			
			String signature = cryptUtils.GetSignature256(orderId);
			
			log.info("signature: {}", signature);
			
			request.setSignature(signature);
			
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			headers.add("channel", "PAYMENT_SERVICE");
			headers.add("traceId", "123123");
			headers.add("saveTrace", "false");
						
        	HttpEntity<OrderRequest> requestEntity = new HttpEntity<>(request, headers);
			
        	// định làm theo hướng chia nhỏ đến từng service nghiệp vụ
//			ResponseEntity<OrderResponse> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity, OrderResponse.class);
//        	response = responseEntity.getBody();
        	
        	// sau đó làm theo hướng viết tập trung và mở rộng service tổng để dễ trace log hơn, dễ mở rộng hơn
        	response = new OrderResponse();
        	response.setStatus(JCode.SUCCESS);
        	response.setMessage("Thành công");
        	Optional<Order> _order = orderService.findById(orderId);
    		if(!_order.isPresent()) {
    			log.info("Không tìm thấy đơn hàng!");
    			throw new RestException(OrderCode.ORDER_NOT_FOUND);
    		}
    		Order order = _order.get();
        	response.setData(order);
        	
        	log.info("response get order by id: {}", mapper.writeValueAsString(response));
			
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
		
		if(responseStr != null) {
        	try {
        		response = mapper.readValue(responseStr, OrderResponse.class);
			} catch (JsonProcessingException e) {
				response = null;
				log.error(e.getMessage(), e);
			}
        }
        
        return response;
	}
}
