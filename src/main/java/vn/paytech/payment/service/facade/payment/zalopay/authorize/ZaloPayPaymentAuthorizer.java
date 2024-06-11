package vn.paytech.payment.service.facade.payment.zalopay.authorize;

import java.util.Date;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JConstants;
import vn.paytech.payment.common.JConstants.BankIssue;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.entity.ZaloPayPaymentOutboxEvent;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.payment.PaymentAuthorizeResponse;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.outbox.zalopay.ZaloPayPaymentOutboxData;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.ZaloPayPaymentOutboxEventService;
import vn.paytech.payment.service.command.Command;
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

	@Override
	public PaymentAuthorizeResponse authorize(PaymentAuthorizeRequest authorizeRequest) throws Exception {
		logger.info("Zalo Authorize Request : {}", authorizeRequest);

		// @formatter:off - Define
		Order order = null;
		Transaction parentTransaction = new Transaction();
		Payment payment = new Payment();
		CoreChannel coreChannel = null;
		User zaloPayAccount = null;
		Long discountAmount = 0l;
		CalculateFeeData calculatePaymentFee = null;
		// @formatter:on

		// @formatter:off - Init
		order = orderService.findById(authorizeRequest.getOrderId());
		orderRequestAuthenticatorService.validateRequest(order, authorizeRequest.getOrderKey());
		coreChannel = coreChannelFactory.createCoreChannel(order);
		zaloPayAccount = userService.findByUserName(BankIssue.ZALOPAY.name().toLowerCase()).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
		discountAmount = coreChannel.getCorePromotion().calculatePromotionAmount();
		calculatePaymentFee = paymentFeeFacade.calculateFee(order.getAmount(), discountAmount, Method.ZALOPAY.name(), order.getChannel());
		// @formatter:on

		// @formatter:off - Validate
		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED,
				OrderCode.ORDER_STATUS_INVALID
		);
		// @formatter:on

		// Transaction
		Date date = new Date();
		parentTransaction.setFromUserId(zaloPayAccount.getId());
		parentTransaction.setStatus(TransactionStatus.CREATED);
		parentTransaction.setToUserId(JConstants.PAYTECH_USER_ID);
		parentTransaction.setAmount(order.getAmount());
		parentTransaction.setFee(0l);
		parentTransaction.setDiscount(discountAmount);
		parentTransaction.setType(TransactionType.PAYMENT.name());
		parentTransaction.setMethod(Method.ZALOPAY.name());
		parentTransaction.setBankCode(BankIssue.ZALOPAY.name());
		parentTransaction.setTransferType(TransferType.INSTANT.name());
		parentTransaction.setChannel(order.getChannel());
		parentTransaction.setRefId(order.getId());
		parentTransaction.setCreateDate(date);
		parentTransaction.setUpdateDate(date);
		parentTransaction.setVerifyCount(0);
		parentTransaction.setFee(calculatePaymentFee.getUserFee());
		parentTransaction
				.setFeeType(calculatePaymentFee.getUserFee() > 0 ? FeeType.SENDER.name() : FeeType.FREE.name());

		// Merchant Fee Transaction
		Transaction merchantFeeTransaction = createMerchantFeeTransaction(order, parentTransaction, coreChannel,
				calculatePaymentFee.getMerchantFee());

		// Payment
		payment.setOrderId(order.getId());
		payment.setAmount(calculatePaymentFee.getPaymentAmount());
		payment.setStatus(PaymentStatus.CREATED);
		payment.setType(TransactionType.PAYMENT.name());
		payment.setBankCode(parentTransaction.getBankCode());
		payment.setMethod(parentTransaction.getMethod());
		payment.setPayerId(order.getPayerId());
		payment.setPayerName(order.getPayerName());
		payment.setPayerEmail(order.getPayerEmail());
		payment.setCreateDate(date);
		payment.setUpdateDate(date);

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
		commandExecutorService.transactionalExecute(
				paymentCommander.doPersistTransaction(parentTransaction), 
				Command.withName ("Set Id Payment & Merchant Fee Transaction").command(() -> {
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
				Optional.ofNullable(merchantFeeTransaction).map(paymentCommander::doPersistTransaction).orElse(Command.skip("Persist Merchant Fee Transaction")),
				doPersistZaloPayPaymentOutboxEvent(outboxEvent)
		);
		// @formatter:on
		return zaloPayConnect.authorize(payment, coreChannel.getConfig(), outboxEvent);
	}

	protected Transaction createMerchantFeeTransaction(Order order, Transaction parentTransaction,
			CoreChannel coreChannel, long feeAmount) {
		if (feeAmount <= 0) {
			return null;
		}
		Date date = new Date();
		Transaction transaction = new Transaction();
		transaction.setFromUserId(coreChannel.getConfig().getId());
		transaction.setStatus(TransactionStatus.CREATED);
		transaction.setToUserId(99l);
		transaction.setChannel(order.getChannel());
		transaction.setAmount(feeAmount);
		transaction.setFee(0l);
		transaction.setDiscount(0l);
		transaction.setType(TransactionType.FEE.name());
		transaction.setMethod(Method.INTERNATIONAL_CARD.name());
		transaction.setFeeType(FeeType.FREE.name());
		transaction.setBankCode(parentTransaction.getBankCode());
		transaction.setTransferType(parentTransaction.getTransferType());
		transaction.setRefId(order.getId());
		transaction.setCreateDate(date);
		transaction.setUpdateDate(date);
		transaction.setVerifyCount(0);
		return transaction;
	}

	protected NamedCommand<?> doPersistZaloPayPaymentOutboxEvent(ZaloPayPaymentOutboxEvent outboxEvent) {
		return new NamedCommand<>("Persist ZaloPayPaymentOutboxEvent", () -> {
			return zaloPayPaymentOutboxEventService.save(outboxEvent);
		});
	}
}
