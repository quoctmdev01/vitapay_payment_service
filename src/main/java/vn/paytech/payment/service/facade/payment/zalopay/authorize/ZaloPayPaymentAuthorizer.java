package vn.paytech.payment.service.facade.payment.zalopay.authorize;

import java.util.Date;
import java.util.Optional;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JConstants.BankIssue;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.entity.ZaloPayPaymentOutboxEvent;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.io.payment.PaymentAuthorizeResponse;
import vn.paytech.payment.outbox.zalopay.ZaloPayPaymentOutboxData;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.ZaloPayPaymentOutboxEventService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.service.facade.payment.DefaultPaymentProcessor;
import vn.paytech.payment.service.facade.payment.PaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.zalopay.connect.ZaloPayConnect;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.CommonUtils;

@RequiredArgsConstructor
@Component
public class ZaloPayPaymentAuthorizer extends DefaultPaymentProcessor implements PaymentAuthorizer {

	private static final Logger logger = LoggerFactory.getLogger(ZaloPayPaymentAuthorizer.class);

	protected final UserService userService;
	protected final ZaloPayConnect zaloPayConnect;
	protected final ZaloPayPaymentOutboxEventService zaloPayPaymentOutboxEventService;
	
	protected User providerAccount;
	
	@PostConstruct
	private void init() {
		providerAccount = userService.findByUserName(BankIssue.ZALOPAY.name().toLowerCase()).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
	}

	@Override
	public PaymentAuthorizeResponse authorize(PaymentAuthorizeRequest authorizeRequest) throws Exception {
		logger.info("Zalo Authorize Request : {}", authorizeRequest);

		// @formatter:off - Define
		Order order = null;
		CoreChannel coreChannel = null;
		User channelAccount = null; 
		Long discountAmount = 0l;
		CalculateFeeData calculatePaymentFee = null;
		// @formatter:on

		// @formatter:off - Init
		order = orderService.findById(authorizeRequest.getOrderId());
		orderRequestAuthenticatorService.validateRequest(order, authorizeRequest.getOrderKey());
		coreChannel = coreChannelFactory.createCoreChannel(order);
		channelAccount = userService.findByUserName(order.getChannel().toUpperCase()).orElseThrow(() -> new RestException(CommonCode.REQUEST_INVALID));
		discountAmount = coreChannel.getCorePromotion().calculatePromotionAmount();
		calculatePaymentFee = paymentFeeFacade.calculateFee(order.getAmount(), discountAmount, Method.ZALOPAY, order.getChannel());
		// @formatter:on

		// @formatter:off - Validate
		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED,
				OrderCode.ORDER_STATUS_INVALID
		);
		// @formatter:on

		Date date = new Date();
		// Transaction
		Transaction parentTransaction = createParentTransaction(order, calculatePaymentFee, providerAccount, date);
		// Merchant Fee Transaction
		Transaction merchantFeeTransaction = createMerchantFeeTransaction(order, parentTransaction, calculatePaymentFee, channelAccount, date);
		// Payment
		Payment payment = createPayment(order, parentTransaction, calculatePaymentFee, date);

		// @formatter:off - Outbox Event
		ZaloPayPaymentOutboxEvent outboxEvent = ZaloPayPaymentOutboxEvent.builder()
				.id(CommonUtils.getNumericUUID())
				.traceId(tracer.currentSpan().context().traceIdString())
				.status(OutboxEventStatus.PENDING)
				.createdTime(date)
				.updatedTime(date)
				.build();
		// @formatter:on

		// @formatter:off
		commandExecutorService.transactional().execute(
				paymentCommander.doPersistTransaction(parentTransaction), 
				Commands.withName ("Set Id Payment & Merchant Fee Transaction").command(() -> {
					payment.setId(parentTransaction.getId());
					payment.setRefId(zaloPayConnect.getRefId(payment));
					try {
						outboxEvent.setData(mapper.writeValueAsString(ZaloPayPaymentOutboxData.builder().id(payment.getId()).build()));
					} catch (JsonProcessingException e) {
						throw new RestException(CommonCode.SYSTEM_ERROR);
					}
					Optional.ofNullable(merchantFeeTransaction).ifPresent(trans -> trans.setParentId(parentTransaction.getId()));
					return null;
				}), 
				paymentCommander.doPersistPayment(payment),
				Optional.ofNullable(merchantFeeTransaction).map(paymentCommander::doPersistTransaction).orElse(Commands.skip("Persist Merchant Fee Transaction")),
				doPersistZaloPayPaymentOutboxEvent(outboxEvent)
		);
		// @formatter:on
		return zaloPayConnect.authorize(payment, coreChannel.getConfig(), outboxEvent);
	}

	protected NamedCommand<?> doPersistZaloPayPaymentOutboxEvent(ZaloPayPaymentOutboxEvent outboxEvent) {
		return Commands.withName("Persist ZaloPayPaymentOutboxEvent").command(() -> {
			return zaloPayPaymentOutboxEventService.save(outboxEvent);
		});
	}
	
}
