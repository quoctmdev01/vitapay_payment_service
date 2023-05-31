package vn.paytech.provider.gateway.controller;

import java.util.Optional;

import javax.validation.constraints.NotBlank;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.JCode.OrderCode;
import vn.paytech.provider.gateway.common.URI;
import vn.paytech.provider.gateway.entity.Order;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.io.OrderRequest;

@RestController
@RequestMapping(URI.ORDER_SERVICE + URI.API + URI.V1)
@Slf4j
public class OrderController extends BaseController {
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/get-order-by-id", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity getOrderById(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestBody OrderRequest request
			) throws RestException, Exception {
		requestBody = mapper.writeValueAsString(request);
		log.info("get Order by id: {}", mapper.writeValueAsString(request));
		Optional<Order> order = orderService.findById(request.getId());
		if(!order.isPresent()) {
			throw new RestException(OrderCode.ORDER_NOT_FOUND);
		}
		log.info("get Order by id: {}", mapper.writeValueAsString(order.get()));
		
		return response(order.get());
	}
}
