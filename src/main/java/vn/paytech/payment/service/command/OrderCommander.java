package vn.paytech.payment.service.command;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.OrderService;

@Service
public class OrderCommander {

	private static final Logger logger = LoggerFactory.getLogger(OrderCommander.class);

	@Autowired
	private OrderService orderService;

	/**
	 * (Only) Persist order vào database
	 */
	public NamedCommand<Void> doPersistOrder(Order order) {
		return new NamedCommand<>("Persist order", () -> {
			orderService.save(order);
			return null;
		});
	}

	// @formatter:off
	public NamedCommand<Void> doUpdateOrderStatus(Order order, OrderStatus status) {
		return new NamedCommand<>("Update Order[" + order.getId()+"] status -> " + status.name(), () -> {
			order.setUpdateDate(new Date());
			if (orderService.updateOrderStatus(order.getId(), status, OrderStatus.valueOf(order.getStatus()), order.getUpdateDate()) != 1) {
				logger.error("Update order status failed. Id : {}, Current Status : {}, Incoming Status : {}", order.getId(), order.getStatus(), status.name());
				throw new RestException(PaymentCode.PAYMENT_UPDATE_STATUS_FAILED, "Cập nhật Order status thất bại.");
			}
			order.setStatus(status);
			return null;
		});
	}
	// @formatter:on
	
}
