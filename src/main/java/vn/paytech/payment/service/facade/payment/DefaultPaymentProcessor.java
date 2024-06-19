package vn.paytech.payment.service.facade.payment;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import javax.validation.Validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import brave.Tracer;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.client.SocketServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;
import vn.paytech.payment.service.CardTokenService;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.MerchantService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.InvoiceCommander;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.OrderCommander;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.service.promotion.CorePromotion;

@Component
public class DefaultPaymentProcessor {

	private static final Logger logger = LoggerFactory.getLogger(DefaultPaymentProcessor.class);

	@Autowired
	protected OrderService orderService;

	@Autowired
	protected PaymentService paymentService;

	@Autowired
	protected TransactionService transactionService;

	@Autowired
	protected UserService userService;

	@Autowired
	protected MerchantService merchantService;

	@Autowired
	protected CardTokenService cardTokenService;

	@Autowired
	protected SocketServiceClient socketServiceClient;

	@Autowired
	protected CoreChannelFactory coreChannelFactory;

	@Autowired
	protected PaymentFeeFacade paymentFeeFacade;

	@Autowired
	protected CommandExecutorService commandExecutorService;

	@Autowired
	protected OrderCommander orderCommander;

	@Autowired
	protected PaymentCommander paymentCommander;

	@Autowired
	protected InvoiceCommander invoiceCommander;

	@Autowired
	protected OrderRequestAuthenticatorService orderRequestAuthenticatorService;

	@Autowired
	protected Validator validator;

	@Autowired
	protected ObjectMapper mapper;

	@Autowired
	protected Tracer tracer;

	@Value("${socket-service.redirectUrl}")
	protected String DEFAULT_REDIRECT_URL;

	@Value("${payment.module.approvePromotions:false}")
	protected boolean approvePromotions;

	// -------------- METHODS --------------

	/**
	 * Xử lý giao dịch thu tiền & tạo invoices
	 * 
	 * @return List<Invoice> : Kết quả tạo invoice
	 */
	protected List<Invoice> executePayment(Order order, Payment payment, Transaction parentTransaction,
			List<Transaction> childTransactions) throws Exception {
		// @formatter:off
		logger.info("[START] => EXECUTE PAYMENT");
		List<Invoice> invoices = new ArrayList<Invoice>();
		commandExecutorService.transactionalExecute(
				orderCommander.doUpdateOrderStatus(order, OrderStatus.PENDING),
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.APPROVED),
				paymentCommander.doPersistPayment(payment), 
				paymentCommander.doProcessMoney(parentTransaction),
				paymentCommander.doPersistTransaction(parentTransaction),
				paymentCommander.doProcessMoney(childTransactions),
				paymentCommander.doPersistTransaction(childTransactions),
				invoiceCommander.doCreateInvoiceAndTransaction(invoices, parentTransaction, order)
		);
		// @formatter:on
		return invoices;
	}

	/**
	 * Gạch hóa đơn và callback cho merchant
	 */
	protected void payBill(Payment payment, List<Invoice> invoices, CoreChannel coreChannel) {
		logger.info("[START] => PAY BILL");
		// @formatter:off
		commandExecutorService.asyncExecute(
				doApproveVoucher(coreChannel),
				invoiceCommander.doApproveInvoices(invoices, payment),
				doCallback(coreChannel)
		);
		// @formatter:on
	}

	// -

	protected Transaction createParentTransaction(Order order, CalculateFeeData calculatePaymentFee, User fromUser,
			Date date) {
		// @formatter:off
		Transaction parentTransaction = new Transaction();
		parentTransaction.setFromUserId(fromUser.getId());
		parentTransaction.setStatus(TransactionStatus.CREATED);
		parentTransaction.setToUserId(99l);
		parentTransaction.setAmount(order.getAmount());
		parentTransaction.setFee(calculatePaymentFee.getUserFee());
		parentTransaction.setFeeType(Optional.ofNullable(calculatePaymentFee.getUserFee()).filter(fee -> fee > 0).map(fee -> FeeType.SENDER).orElse(FeeType.FREE).name());
		parentTransaction.setDiscount(calculatePaymentFee.getDiscount());
		parentTransaction.setType(TransactionType.PAYMENT.name());
		parentTransaction.setMethod(calculatePaymentFee.getMethod().name());
		parentTransaction.setTransferType(TransferType.INSTANT.name());
		parentTransaction.setChannel(order.getChannel());
		parentTransaction.setRefId(order.getId());
		parentTransaction.setCreateDate(date);
		parentTransaction.setUpdateDate(date);
		parentTransaction.setVerifyCount(0);
		return parentTransaction;
		// @formatter:on
	}

	protected Payment createPayment(Order order, Transaction parentTransaction, CalculateFeeData calculatePaymentFee, Date date) {
		// @formatter:off
		Payment payment = new Payment();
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
		return payment;
		// @formatter:on
	}

	protected Transaction createMerchantFeeTransaction(Order order, Transaction parentTransaction,
			CalculateFeeData calculatePaymentFee, User channelUser, Date date) {
		if (calculatePaymentFee.getMerchantFee() == 0) {
			return null;
		}
		Transaction transaction = new Transaction();
		transaction.setFromUserId(channelUser.getId());
		transaction.setStatus(TransactionStatus.CREATED);
		transaction.setToUserId(99l);
		transaction.setChannel(order.getChannel());
		transaction.setAmount(calculatePaymentFee.getMerchantFee());
		transaction.setFee(0l);
		transaction.setDiscount(0l);
		transaction.setType(TransactionType.FEE.name());
		transaction.setMethod(parentTransaction.getMethod());
		transaction.setFeeType(FeeType.FREE.name());
		transaction.setBankCode(parentTransaction.getBankCode());
		transaction.setTransferType(parentTransaction.getTransferType());
		transaction.setRefId(order.getId());
		transaction.setCreateDate(date);
		transaction.setUpdateDate(date);
		transaction.setVerifyCount(0);
		return transaction;
	}

	// -------------- COMMANDS --------------

	protected NamedCommand<Void> doIpn(CoreChannel channelOrder) {
		// @formatter:off
		return Command.withName("Channel " + channelOrder.getConfig().getChannel() + " ipn.").command(() -> {
			try {
				channelOrder.doIpn();
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Channel " + channelOrder.getConfig().getChannel() + " ipn xảy ra lỗi.");
			}
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<Void> doCallback(CoreChannel channelOrder) {
		// @formatter:off
		return Command.withName("Channel " + channelOrder.getConfig().getChannel() + " approve.").command(() -> {
			try {
				channelOrder.doApprove();
			} catch (Exception e) {
				logger.info(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Channel " + channelOrder.getConfig().getChannel() + " approve xảy ra lỗi.");
			}
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<Void> doRedirectUser(CoreChannel coreChannel, PaymentResultCode resultCode, String message) {
		return doRedirectUser(coreChannel, resultCode, message, false);
	}

	protected NamedCommand<Void> doRedirectUser(CoreChannel coreChannel, PaymentResultCode resultCode, String message,
			boolean forceMessage) {
		// @formatter:off
		return Command.withName("Redirect User : Result[" + resultCode.name() + "]").command(() -> {
			socketServiceClient.redirectUser(coreChannel, PaymentResultCode.OK, "Thành công", forceMessage);
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<?> doUnlockVoucher(CoreChannel coreChannel) {
		// @formatter:off
		return Optional.ofNullable(coreChannel)
					.map(CoreChannel::getCorePromotion)
					.map(CorePromotion::getPromotions)
					.map(List::isEmpty)
					.map(x -> !x)
					.orElse(false) ? 
			Command.withName("Unlock Vouchers : Size[" + coreChannel.getCorePromotion().getPromotions().size() + "]").command(() -> {
				try {
					coreChannel.getCorePromotion().doUnlock();
				} catch (Exception e) {
					logger.error(e.getMessage(), e);
					throw new RestException(CommonCode.SYSTEM_ERROR, "Có lỗi xảy ra khi unlock promotion.");
				}
				return null;
			}) : Command.skip("Unlock Vouchers");
		// @formatter:on
	}

	protected NamedCommand<?> doApproveVoucher(CoreChannel coreChannel) {
		// @formatter:off
		return Optional.ofNullable(coreChannel)
				.map(CoreChannel::getCorePromotion)
				.map(CorePromotion::getPromotions)
				.map(List::isEmpty)
				.map(x -> !x)
				.orElse(false) && approvePromotions ? 
			Command.withName("Approve Vouchers : Size[" + coreChannel.getCorePromotion().getPromotions().size() + "]").command(() -> {
				try {
					coreChannel.getCorePromotion().doApprove();
				} catch (Exception e) {
					logger.error(e.getMessage(), e);
					throw new RestException(CommonCode.SYSTEM_ERROR, "Có lỗi xảy ra khi approve promotion.");
				}
				return null;
			}) : Command.skip("Approve Vouchers");
		// @formatter:on
	}

}
