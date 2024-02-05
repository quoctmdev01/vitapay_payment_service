package vn.paytech.payment.security.test;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.Order;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;

@ConditionalOnProperty(value = "napas.dev-mode", havingValue = "true")
@Primary
@Service
public class OrderRequestAuthenticatorServiceTest extends OrderRequestAuthenticatorService {

	@Override
	public void validateRequest(Order order, String orderKey) {
	}

	@Override
	public void validateRequest(String orderId, String channel, String orderKey) {
	}
	
}
