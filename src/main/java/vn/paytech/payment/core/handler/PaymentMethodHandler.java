package vn.paytech.payment.core.handler;

import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.core.operation.PaymentOperation;
import vn.paytech.payment.core.operation.data.PaymentOperationData;
import vn.paytech.payment.core.payment_method.PaymentMethod;
import vn.paytech.payment.core.payment_option.PaymentOption;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;

public interface PaymentMethodHandler<T, R> {

	PaymentOperation<PaymentOperationData> attempt(String id, long amount, Order order, PaymentMethod paymentMethod,
			PaymentOption paymentOption, CoreChannel merchantChannel);

	PaymentOperation<PaymentOperationData> approve(T approveRequest);

	PaymentOperation<PaymentOperationData> result(R resultRequest);

	PaymentOperation<PaymentOperationData> retrieve(Payment payment);

}
