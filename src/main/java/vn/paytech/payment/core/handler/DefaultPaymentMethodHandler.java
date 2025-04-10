package vn.paytech.payment.core.handler;

import java.util.Date;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.core.operation.PaymentOperation;
import vn.paytech.payment.core.operation.PaymentOperationResult;
import vn.paytech.payment.core.operation.data.PaymentOperationData;
import vn.paytech.payment.core.payment_method.PaymentMethod;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.exception.RestException;

@Component
@RequiredArgsConstructor
public abstract class DefaultPaymentMethodHandler<T, R> implements PaymentMethodHandler<T, R> {

	protected PaymentProvider getPaymentProvider() {
		return this.getClass().getAnnotation(PaymentHandler.class).provider();
	}

	@Override
	public PaymentOperation<PaymentOperationData> retrieve(Payment payment) {
		// @formatter:off
		switch (PaymentStatus.valueOf(payment.getStatus())) {
		case FAILED:
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.FAILED)
					.data(PaymentOperationData.builder().payment(payment).build())
					.build();
		case APPROVED:
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.SUCCEEDED)
					.data(PaymentOperationData.builder().payment(payment).build())
					.build();
		default:
			return PaymentOperation.<PaymentOperationData>builder()
					.result(PaymentOperationResult.PENDING)
					.data(PaymentOperationData.builder().payment(payment).build())
					.build();
		}
		// @formatter:on
	}

	@Override
	public PaymentOperation<PaymentOperationData> result(R resultRequest) {
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
	}

	/**
	 * Khởi tạo Payment
	 */
	protected Payment createPayment(String id, long amount, Order order, PaymentMethod paymentMethod) {
		// @formatter:off
		Payment payment = new Payment();
		payment.setId(id);
		payment.setOrderId(order.getId());
		payment.setAmount(amount);
		payment.setStatus(PaymentStatus.CREATED);
		payment.setMethod(paymentMethod.getMethod().name());
		payment.setType(TransactionType.PAYMENT.name());
		payment.setPayerId(order.getPayerId());
		payment.setPayerName(order.getPayerName());
		payment.setPayerPhone(order.getPayerPhone());
		payment.setPayerEmail(order.getPayerEmail());
		payment.setCreateDate(new Date());
		payment.setUpdateDate(new Date());
		payment.setProvider(this.getPaymentProvider().name());
		return payment;
		// @formatter:on
	}

}
