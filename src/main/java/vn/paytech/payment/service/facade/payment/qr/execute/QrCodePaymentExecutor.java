package vn.paytech.payment.service.facade.payment.qr.execute;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.client.EMoneyServiceClient;
import vn.paytech.payment.client.SocketServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JCode.WalletCode;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.QRCodeResource;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.io.emoney.EmoneyIpnResponse;
import vn.paytech.payment.io.emoney.EmoneyIpnResponseCode;
import vn.paytech.payment.io.emoney.QRCodeVAIPNRequest;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.QRCodeResourceService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.InvoiceCommander;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.OrderCommander;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.facade.payment.qr.execute.exception.EmoneyQrCodeException;
import vn.paytech.payment.service.facade.payment.qr.execute.exception.EmoneyQrCodeMistakenPaymentException;
import vn.paytech.payment.service.facade.refund.RefundFacade;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.CommonUtils;

@RequiredArgsConstructor
@Component
public class QrCodePaymentExecutor {

	private static final Logger logger = LoggerFactory.getLogger(QrCodePaymentExecutor.class);

	protected final RefundFacade refundFacade;

	protected final PaymentService paymentService;
	protected final TransactionService transactionService;
	protected final OrderService orderService;
	protected final QRCodeResourceService qrCodeResourceService;

	protected final SocketServiceClient socketServiceClient;
	protected final EMoneyServiceClient emoneyServiceClient;
	protected final CoreChannelFactory coreChannelFactory;

	protected final CommandExecutorService commandExecutorService;
	protected final PaymentCommander paymentCommander;
	protected final InvoiceCommander invoiceCommander;
	protected final OrderCommander orderCommander;

	public EmoneyIpnResponse execute(QRCodeVAIPNRequest request) throws Exception {
		Payment payment = null;
		Transaction parentTransaction = null;
		Order order = null;
		CoreChannel channelOrder = null;
		List<Invoice> invoices = null;

		QRCodeResource qrCodeResource = null;

		// @formatter:off - Truy vấn & validate
		try {
			logger.info("[START] => VALIDATE");
			payment = paymentService.findById(request.getMappingId());
			parentTransaction = transactionService.findById(request.getMappingId());
			order = orderService.findById(payment.getOrderId());
			qrCodeResource = qrCodeResourceService.findQRCodeResource(payment.getId(), request.getResourceId()).orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy payment với mapping id và resource id."));
			channelOrder = coreChannelFactory.createCoreChannel(order.getChannel());
			channelOrder.setOrder(order);
			channelOrder.setTransaction(parentTransaction);
			emoneyServiceClient.verifyChecksumIPN(request, qrCodeResource);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.NOF, "Thông tin giao dịch không hợp lệ.");
		}
		// @formatter:on

		// @formatter:off - Thanh toán
		try {
			logger.info("[EXECUTE] => PAYMENT");
			invoices = approvePayment(request, order, payment, parentTransaction, qrCodeResource, channelOrder);
		} catch (EmoneyQrCodeMistakenPaymentException e) {
			logger.error(e.getMessage(), e);
			recordMistakenPayment(request, order, payment, parentTransaction, e.getPaymentStatus(), channelOrder, e.getMessage());
			commandExecutorService.asyncExecute(
					doRedirectClient(e.getPaymentResultCode(), e.getMessage(), order, parentTransaction.getId(), request.getAmount(), payment.getMethod())
			);
			return new EmoneyIpnResponse(e.getEmoneyIpnResponse(), e.getEmoneyIpnResponse().name());
		} catch (EmoneyQrCodeException e) {
			logger.error(e.getMessage(), e);
			commandExecutorService.asyncExecute(
					doRedirectClient(e.getPaymentResultCode(), e.getMessage(), order, parentTransaction.getId(), request.getAmount(), payment.getMethod())
			);
			return new EmoneyIpnResponse(e.getEmoneyIpnResponse(), e.getEmoneyIpnResponse().name());
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			commandExecutorService.asyncExecute(
					doRedirectClient(PaymentResultCode.PENDING, "Hệ thống đang bận, hãy thử lại sau.", order, parentTransaction.getId(), request.getAmount(), payment.getMethod())
			);
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.BUS, EmoneyIpnResponseCode.BUS.name());
		}
		// @formatter:on
		
		// @formatter:off - Gạch nợ
		// Điều hướng user
		commandExecutorService.asyncExecute(
				doRedirectClient(PaymentResultCode.OK, "Thanh toán thành công.", order, parentTransaction.getId(), request.getAmount(), payment.getMethod())
		);
		// Ipn
		commandExecutorService.asyncExecute(doIpnOrderChannel(channelOrder));
		
		logger.info("[START] => PAY BILL");
		commandExecutorService.asyncExecute(
				invoiceCommander.doApproveInvoices(invoices, payment),
				doApproveOrderChannel(channelOrder, order.getChannel())
		);
		// @formatter:on
		return new EmoneyIpnResponse(EmoneyIpnResponseCode.SUC, EmoneyIpnResponseCode.SUC.name());

	}

	public List<Invoice> approvePayment(QRCodeVAIPNRequest request, Order order, Payment payment,
			Transaction parentTransaction, QRCodeResource qrCodeResource, CoreChannel channelOrder)
			throws RestException, Exception {
		// @formatter:off - Check thanh toán nhầm
		if (request.getAmount().longValue() != payment.getAmount().longValue()) {
			logger.warn("[QRCODE IPN ERROR : AMOUNT_INVALID] - IPN Amount [{}] != Payment Amount [{}].", request.getAmount(), payment.getAmount());
			throw new EmoneyQrCodeMistakenPaymentException(PaymentStatus.AMOUNT_INVALID, EmoneyIpnResponseCode.WOA, PaymentResultCode.AMOUNT_INVALID, PaymentCode.AMOUNT_INVALID, "Giao dịch sai số tiền");
		}
		
		if (order.getStatus().equals(OrderStatus.TIMEOUT.name()) || order.getStatus().equals(OrderStatus.QRCODE_TIMEOUT.name())) { 
			logger.warn("[QRCODE IPN ERROR : ORDER_TIMEOUT] - Thanh toán đơn hàng đã quá hạn.");
			throw new EmoneyQrCodeMistakenPaymentException(PaymentStatus.OVERDUE, EmoneyIpnResponseCode.EOP, PaymentResultCode.OVERDUE_PAYMENT, PaymentCode.OVERDUE_PAYMENT, "Thanh toán quá hạn");
		}
		
		if (order.getStatus().equals(OrderStatus.CANCEL_BY_WEBVIEW_USER.name())) { 
			logger.warn("[QRCODE IPN ERROR : CANCEL_BY_WEBVIEW_USER] - Thanh toán đơn hàng đã bị hủy.");
			throw new EmoneyQrCodeMistakenPaymentException(PaymentStatus.ORDER_CANCELLED, EmoneyIpnResponseCode.EOP, PaymentResultCode.FAILED, PaymentCode.ORDER_CANCELLED, "Đơn hàng đã bị hủy trước đó");
		}
		
		if (!payment.getStatus().equals(PaymentStatus.VA_QRCODE_CREATED_SUCCESS.name())) { 
			logger.warn("[QRCODE IPN ERROR : DUPLICATE_PAYMENT] - Thanh toán nhiều lần.");
			throw new EmoneyQrCodeMistakenPaymentException(PaymentStatus.DUPLICATE_PAYMENT, EmoneyIpnResponseCode.DUP, PaymentResultCode.FAILED, WalletCode.DUPLICATE_PAYMENT, "Thanh toán nhiều lần");
		}
		
		if (!request.getAccountNumber().equals(qrCodeResource.getAccountNumber())) {
			logger.warn("[QRCODE IPN ERROR : IPN_ACCOUNT_NUMBER_INVALID] - Thanh toán sai số tài khoản.");
			throw new EmoneyQrCodeMistakenPaymentException(PaymentStatus.IPN_ACCOUNT_NUMBER_INVALID, EmoneyIpnResponseCode.NOF, PaymentResultCode.FAILED, PaymentCode.IPN_ACCOUNT_NUMBER_INVALID, "Sai số tài khoản");
		}
		// @formatter:on

		// @formatter:off - Check trạng thái của emoney
		switch (request.getStatus()) {
		case "SUC":
		case "WOR":
			break;
		default:
			throw new RestException(PaymentCode.PAYMENT_STATUS_INVALID, "Trạng thái IPN không hợp lệ : " + request.getStatus());
		}
		
		AssertUtil.isTrue(
				order.getStatus().equals(OrderStatus.CREATED.name()), 
				OrderCode.ORDER_STATUS_APPROVED,
				"Đơn hàng đã hoàn thành, không được phép thực hiện lại"
		);
		// @formatter:on

		List<Invoice> invoices = new ArrayList<Invoice>();
		List<Transaction> childTransactions = transactionService.findByParentId(parentTransaction.getId());
		payment.setRefId(request.getTransactionId());
		qrCodeResource.setTransactionId(request.getTransactionId());

		// @formatter:off - Xử lý giao dịch
		commandExecutorService.transactionalExecute(
				doPersistQRCodeResource(qrCodeResource),
				paymentCommander.doPersistPayment(payment),
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.APPROVED),
				orderCommander.doUpdateOrderStatus(order, OrderStatus.PENDING),
				paymentCommander.doProcessMoney(parentTransaction),
				paymentCommander.doProcessMoney(childTransactions),
				invoiceCommander.doCreateInvoiceAndTransaction(invoices, parentTransaction, order),
				doCheckPaymentDuplicate(request.getTransactionId(), order.getId())
		);
		// @formatter:on
		return invoices;
	}

	protected void recordMistakenPayment(QRCodeVAIPNRequest request, Order order, Payment payment,
			Transaction parentTransaction, PaymentStatus paymentStatus, CoreChannel coreChannel, String reason) {
		try {
			logger.warn("Đang process mistaken transaction [{}].", paymentStatus);
			// @formatter:off - Init Payment & Transaction
			Date date = new Date();
			Payment invalidPayment = new Payment();
			Transaction invalidTransaction = new Transaction();
			BeanUtils.copyProperties(payment, invalidPayment, "id", "amount", "authorizationId", "createDate", "updateDate");
			BeanUtils.copyProperties(parentTransaction, invalidTransaction, "id", "amount", "fee", "createDate", "updateDate");
			invalidPayment.setRefId(request.getTransactionId());
			invalidPayment.setAmount(request.getAmount());
			invalidPayment.setStatus(paymentStatus);
			invalidPayment.setCreateDate(date);
			invalidPayment.setUpdateDate(date);

			invalidTransaction.setAmount(request.getAmount());
			invalidTransaction.setFee(0l);
			invalidTransaction.setStatus(TransactionStatus.PENDING);
			invalidTransaction.setNote(reason);
			invalidTransaction.setCreateDate(date);
			invalidTransaction.setUpdateDate(date);
			// @formatter:on

			// @formatter:off 
			commandExecutorService.transactionalExecute(
					paymentCommander.doPersistTransaction(invalidTransaction),
					Command.withName("Set invalid payment id với transaction id.").command(() -> {
						invalidPayment.setId(invalidTransaction.getId());
						return null;
					}),
					paymentCommander.doPersistPayment(invalidPayment),
					invoiceCommander.doCreateInvoiceAndTransaction(new ArrayList<>(), invalidTransaction, order),
					paymentCommander.doProcessMoney(invalidTransaction),
					doCheckPaymentDuplicate(request.getTransactionId(), order.getId())
			);
			commandExecutorService.asyncExecute(
					doCreateRequestRefund(invalidPayment, order, coreChannel)
			);
			// @formatter:on
		} catch (FailureResultRestException e) {
			throw new RestException(WalletCode.DUPLICATE_REQUEST);
		}
	}

	// ----------------------- COMMAND -----------------------

	/**
	 * Persist qrCodeResource
	 */
	private NamedCommand<Void> doPersistQRCodeResource(QRCodeResource qrCodeResource) {
		return Command.withName("Persist QrCodeResource").command(() -> {
			qrCodeResourceService.save(qrCodeResource);
			return null;
		});
	}

	/**
	 * Check mã FT có bị duplicate request không
	 * 
	 * @params refId : Transaction Id IPN Emoney
	 * @throws : FailedResultRestException Lỗi khi xuất hiện 2 mã trên cùng 1 order
	 */
	private NamedCommand<Void> doCheckPaymentDuplicate(String refId, String orderId) {
		// @formatter:off
		return Command.withName("Check payment duplicate ipn").command(() -> {
			int rs = paymentService.countPaymentByRefIdAndOrderId(refId, orderId, null);
			if (rs > 1) {
				throw new FailureResultRestException(WalletCode.DUPLICATE_REQUEST, "Trùng mã giao dịch, vui lòng kiểm tra lại!");
			}
			return null;
		});
		// @formatter:on
	}

	/**
	 * Post approve CoreChannel
	 */
	private NamedCommand<Void> doApproveOrderChannel(CoreChannel channelOrder, String channel) {
		return Command.withName("Channel " + channel + " approve.").command(() -> {
			try {
				channelOrder.doApprove();
			} catch (Exception e) {
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
			return null;
		});
	}

	private NamedCommand<Void> doIpnOrderChannel(CoreChannel channelOrder) {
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

	/**
	 * Chuyển hướng user
	 */
	private NamedCommand<Void> doRedirectClient(PaymentResultCode resultCode, String message, Order order,
			String transactionId, long amount, String method) {
		// @formatter:off
		return Command.withName("Request socket service.").command(() -> {
			socketServiceClient.redirectUser(resultCode, message, order, transactionId, amount, method);
			return null;
		});
		// @formatter:on
	}

	/**
	 * Tạo refund request
	 */
	private NamedCommand<Void> doCreateRequestRefund(Payment payment, Order order, CoreChannel coreChannel) {
		// @formatter:off
		return Command.withName("Request Refund Tự Động.").command(() -> {
			try {
				TransactionRefundRequest refundRequest = refundFacade.requestRefundTransaction(new RefundRequest(CommonUtils.getNumericUUID(), payment.getId(), payment.getAmount(), TransactionRefundType.REFUND_ONLY.name(), null, 99, null, null, "Giao dịch hết hạn thanh toán."), coreChannel);
//				refundFacade.confirmRefundTransaction(new RefundRequest(refundRequest.getRefId()), coreChannel);
			} catch (Exception e) {
				logger.info(e.getMessage(), e);
			}
			return null;
		});
		// @formatter:on
	}

}
