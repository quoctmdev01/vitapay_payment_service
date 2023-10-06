package vn.paytech.payment.service.facade;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.client.EMoneyServiceClient;
import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.MerchantCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JCode.WalletCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.InvoiceStatus;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.QRCodeResource;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailedResultRestException;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.io.TransactionCreateRequest;
import vn.paytech.payment.io.emoney.QRCodeEMoneyResponse;
import vn.paytech.payment.io.emoney.QRCodeRequest;
import vn.paytech.payment.io.emoney.QRCodeVAIPNRequest;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.QRCodeResourceService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.TransactionalExecutorService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.InvoiceCommander;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.OrderCommander;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.Utils;

@Service
public class QrCodePaymentFacade {

	private static final Logger logger = LoggerFactory.getLogger(QrCodePaymentFacade.class);

	private final PaymentService paymentService;
	private final TransactionService transactionService;
	private final UserService userService;
	private final OrderService orderService;
	private final QRCodeResourceService qrCodeResourceService;
	private final EMoneyServiceClient emoneyServiceClient;
	private final PaymentServiceClient paymentServiceClient;
	private final TransactionalExecutorService transactionalExecutorService;
	private final CoreChannelFactory coreChannelFactory;
	private PaymentCommander paymentCommander;
	private OrderCommander orderCommander;
	private InvoiceCommander invoiceCommander;

	@Value("${emoney.api.prefixQrCode}")
	protected String emoneyPrefixQrcode;

	@Value("${vitapay-wallet-service.emoney-user}")
	protected Long emoneyUserId;

	@Value("${vitapay-wallet-service.vitapay-user}")
	protected Long vitapayUserId;

	// @formatter:off
	public QrCodePaymentFacade(
				PaymentService paymentService, 
				TransactionService transactionService,
				UserService userService,
				OrderService orderService, 
				QRCodeResourceService qrCodeResourceService,
				EMoneyServiceClient emoneyServiceClient,
				PaymentServiceClient paymentServiceClient,
				TransactionalExecutorService transactionalExecutorService,
				CoreChannelFactory coreChannelFactory,
				PaymentCommander paymentCommander,
				OrderCommander orderCommander,
				InvoiceCommander invoiceCommander) {
		this.paymentService = paymentService;
		this.transactionService = transactionService;
		this.userService = userService;
		this.orderService = orderService;
		this.qrCodeResourceService = qrCodeResourceService;
		this.emoneyServiceClient = emoneyServiceClient;
		this.paymentServiceClient = paymentServiceClient;
		this.transactionalExecutorService = transactionalExecutorService;
		this.coreChannelFactory = coreChannelFactory;
		this.paymentCommander = paymentCommander;
		this.orderCommander = orderCommander;
		this.invoiceCommander = invoiceCommander;
	}
	// @formatter:on

	// -------------------------QR CODE VA IPN-------------------------
	// @formatter:off
	public Order qrCodeVaIPN(QRCodeVAIPNRequest request) throws RestException, Exception {
		// @formatter:on
		Transaction parentTransaction = transactionService.findById(request.getMappingId());
		Payment payment = paymentService.findById(request.getMappingId());
		QRCodeResource qrCodeResource = qrCodeResourceService
				.findQRCodeResource(payment.getId(), request.getResourceId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND,
						"Không tìm thấy payment với mapping id và resource id."));
		Order order = orderService.findById(payment.getOrderId());
		CoreChannel channelOrder = coreChannelFactory.createCoreChannel(order.getChannel());
		channelOrder.setOrder(order);
		channelOrder.setTransaction(parentTransaction);

		logger.info("Đã lấy liệu, đang kiểm tra.");

		emoneyServiceClient.verifyChecksumIPN(request, qrCodeResource);

		// Check amount invalid
		if (request.getAmount() != (parentTransaction.getAmount() + parentTransaction.getFee())) {
			logger.warn("Request QR IPN Amount ({}) != Payment Amount ({}). Payment -> AMOUNT_INVALID",
					request.getAmount(), parentTransaction.getAmount());
			ServiceResponseCode errorCode = PaymentCode.AMOUNT_INVALID;
			String errorMessage = "Số tiền không khớp, vui lòng kiểm tra lại!";

			try {
				Payment invalidPayment = new Payment();
				Transaction invalidTransaction = new Transaction();

				BeanUtils.copyProperties(payment, invalidPayment, "id", "amount", "authorizationId", "createDate",
						"updateDate");
				BeanUtils.copyProperties(parentTransaction, invalidTransaction, "id", "amount", "fee", "createDate",
						"updateDate");

				Date date = new Date();
				invalidPayment.setRefId(request.getTransactionId());
				invalidPayment.setAmount(request.getAmount());
				invalidPayment.setStatus(PaymentStatus.AMOUNT_INVALID);
				invalidPayment.setCreateDate(date);
				invalidPayment.setUpdateDate(date);

				invalidTransaction.setAmount(request.getAmount());
				invalidTransaction.setFee(0l);
				invalidTransaction.setStatus(TransactionStatus.PENDING);
				invalidTransaction.setNote("Giao dịch sai số tiền.");
				invalidTransaction.setCreateDate(date);
				invalidTransaction.setUpdateDate(date);

				logger.warn("Đang process invalid amount transaction.");
				// @formatter:off
				transactionalExecutorService.transactionalExecute(
						paymentCommander.doPersistTransaction(invalidTransaction),
						new NamedCommand("Set invalid payment id với transaction id.", () -> {
							invalidPayment.setId(invalidTransaction.getId());
						}),
						paymentCommander.doPersistPayment(invalidPayment),
						invoiceCommander.doCreateInvoiceAndTransaction(new ArrayList<>(), invalidTransaction, order),
						paymentCommander.doProcessMoney(invalidTransaction),
						doCheckPaymentDuplicate(request.getTransactionId(), order.getId())
				);
				// @formatter:on
			} catch (FailedResultRestException e) {
				errorCode = WalletCode.DUPLICATE_REQUEST;
				errorMessage = "Trùng mã giao dịch, vui lòng kiểm tra lại!";
			}
			// NOTE : tạm bỏ notify cho merchant
//			channelOrder.doPushNotify(errorCode.getCode(), errorMessage);
			throw new RestException(errorCode, errorMessage);
		}

		// Check Duplicate payment / request
		if (PaymentStatus.valueOf(payment.getStatus()) != PaymentStatus.VA_QRCODE_CREATED_SUCCESS) {
			ServiceResponseCode errorCode = WalletCode.DUPLICATE_REQUEST;
			String errorMessage = "Trùng mã giao dịch, vui lòng kiểm tra lại!";
			if (!payment.getRefId().equals(request.getTransactionId())) {
				try {
					Payment invalidPayment = new Payment();
					Transaction invalidTransaction = new Transaction();

					BeanUtils.copyProperties(payment, invalidPayment, "id", "amount", "createDate", "updateDate");
					BeanUtils.copyProperties(parentTransaction, invalidTransaction, "id", "amount", "fee", "createDate",
							"updateDate");

					Date date = new Date();
					invalidPayment.setRefId(request.getTransactionId());
					invalidPayment.setAmount(request.getAmount());
					invalidPayment.setStatus(PaymentStatus.DUPLICATE_PAYMENT);
					invalidPayment.setCreateDate(date);
					invalidPayment.setUpdateDate(date);

					invalidTransaction.setAmount(request.getAmount());
					invalidTransaction.setFee(0l);
					invalidTransaction.setStatus(TransactionStatus.PENDING);
					invalidTransaction.setNote("Giao dịch bị lặp.");
					invalidTransaction.setCreateDate(date);
					invalidTransaction.setUpdateDate(date);

					// @formatter:off
					transactionalExecutorService.transactionalExecute(
							paymentCommander.doPersistTransaction(invalidTransaction),
							new NamedCommand("Set duplicate payment id với transaction id.", () -> {
								invalidPayment.setId(invalidTransaction.getId());
							}),
							paymentCommander.doPersistPayment(invalidPayment),
							invoiceCommander.doCreateInvoiceAndTransaction(new ArrayList<>(), invalidTransaction, order),
							paymentCommander.doProcessMoney(invalidTransaction),
							doCheckPaymentDuplicate(request.getTransactionId(), order.getId())
					);
					// @formatter:on
					errorCode = WalletCode.DUPLICATE_PAYMENT;
					errorMessage = "Trùng mã giao dịch, vui lòng kiểm tra lại!";
				} catch (Exception e) {
					logger.error(e.getMessage(), e);
				}
			}
			// NOTE : tạm bỏ notify cho merchant
//			channelOrder.doPushNotify(errorCode.getCode(), errorMessage);
			throw new RestException(errorCode, errorMessage);
		}

		// Check trạng thái của emoney
		switch (request.getStatus()) {
		case "SUC":
		case "WOR":
			break;
		default:
			throw new RestException(PaymentCode.PAYMENT_STATUS_INVALID,
					"Trạng thái IPN không hợp lệ : " + request.getStatus());
		}

		// @formatter:off
//		AssertUtil.isTrue(
//				request.getAccountNumber().equals(qrCodeResource.getAccountNumber()),
//				MerchantCode.MERCHANT_CODE_INVALID, 
//				"Số tài khoản không hợp lệ."
//		);
		// @formatter:on
		
		// check số tài khoản không khớp
		if(!request.getAccountNumber().equals(qrCodeResource.getAccountNumber())) {
			logger.warn("Request QR IPN AccountNumber ({}) != QRCodeResource AccountNumber ({}). Payment -> IPN_ACCOUNT_NUMBER_INVALID",
					request.getAccountNumber(), qrCodeResource.getAccountNumber());
			ServiceResponseCode errorCode = PaymentCode.IPN_ACCOUNT_NUMBER_INVALID;
			String errorMessage = "Số tài khoản không khớp, vui lòng kiểm tra lại!";

			try {
				Payment invalidPayment = new Payment();
				Transaction invalidTransaction = new Transaction();

				BeanUtils.copyProperties(payment, invalidPayment, "id", "amount", "authorizationId", "createDate",
						"updateDate");
				BeanUtils.copyProperties(parentTransaction, invalidTransaction, "id", "amount", "fee", "createDate",
						"updateDate");

				Date date = new Date();
				invalidPayment.setRefId(request.getTransactionId());
				invalidPayment.setAmount(request.getAmount());
				invalidPayment.setStatus(PaymentStatus.IPN_ACCOUNT_NUMBER_INVALID);
				invalidPayment.setCreateDate(date);
				invalidPayment.setUpdateDate(date);

				invalidTransaction.setAmount(request.getAmount());
				invalidTransaction.setFee(0l);
				invalidTransaction.setStatus(TransactionStatus.PENDING);
				invalidTransaction.setNote("Giao dịch sai số tài khoản.");
				invalidTransaction.setCreateDate(date);
				invalidTransaction.setUpdateDate(date);

				logger.warn("Đang process invalid account number.");
				// @formatter:off
				transactionalExecutorService.transactionalExecute(
						paymentCommander.doPersistTransaction(invalidTransaction),
						new NamedCommand("Set invalid payment id với transaction id.", () -> {
							invalidPayment.setId(invalidTransaction.getId());
						}),
						paymentCommander.doPersistPayment(invalidPayment),
						invoiceCommander.doCreateInvoiceAndTransaction(new ArrayList<>(), invalidTransaction, order),
						paymentCommander.doProcessMoney(invalidTransaction),
						doCheckPaymentDuplicate(request.getTransactionId(), order.getId())
				);
				// @formatter:on
			} catch (FailedResultRestException e) {
				errorCode = WalletCode.DUPLICATE_REQUEST;
				errorMessage = "Trùng mã giao dịch, vui lòng kiểm tra lại!";
			}
			// NOTE : tạm bỏ notify cho merchant
//			channelOrder.doPushNotify(errorCode.getCode(), errorMessage);
			throw new RestException(errorCode, errorMessage);
		}
		

		List<Invoice> invoices = new ArrayList<Invoice>();
		// lôi giao dịch con lên nếu có để xử lý
		List<Transaction> childTransactions = transactionService.findByParentId(parentTransaction.getId());

		payment.setRefId(request.getTransactionId());
		qrCodeResource.setTransactionId(request.getTransactionId());

		// @formatter:off
		AssertUtil.isTrue(
				order.getStatus().equals(OrderStatus.CREATED.name()), 
				OrderCode.ORDER_STATUS_APPROVED,
				"Đơn hàng đã hoàn thành, không được phép thực hiện lại"
				);
		// @formatter:on

		// Xử lý giao dịch
		// @formatter:off
		transactionalExecutorService.transactionalExecute(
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

		// Gạch bill
		for (Invoice invoice : invoices) {
			Transaction transaction = transactionService.findById(invoice.getId());
			switch (TransactionStatus.valueOf(transaction.getStatus())) {
			case APPROVED:
				continue;
			case PROCESSING:
				// @formatter:off
				transactionalExecutorService.transactionalExecute(
						paymentCommander.doUpdateTransactionStatus(transaction, TransactionStatus.PENDING),
						invoiceCommander.doUpdateInvoiceStatus(invoice, InvoiceStatus.PENDING)
				);
				// @formatter:on
			case PENDING:
				// @formatter:off
				transactionalExecutorService.transactionalExecute(
						invoiceCommander.doApproveInvoice(invoice, payment)
				);
				// @formatter:on
				break;
			default:
				throw new RestException(TransactionCode.TRANSACTION_STATUS_INVALID);
			}
		}

		// @formatter:off
		transactionalExecutorService.transactionalExecute(
				orderCommander.doUpdateOrderStatus(order, OrderStatus.APPROVED)
		);
		// @formatter:on

		channelOrder.doApprove();
		return order;
	}

	// -------------------------QR CODE REQUEST-------------------------
	public QRCodeEMoneyResponse qrCodeRequest(String channel, QRCodeRequest request) throws Exception {
		Order order = orderService.findById(request.getOrderId());

		// @formatter:off
		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED, 
				OrderCode.ORDER_STATUS_INVALID, 
				"Đơn hàng đã được thanh toán, không thể tạo mã nộp tiền."
		);
		// @formatter:on

		User channelUser = userService.findByUserName(order.getChannel().toUpperCase())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy thông tin merchant"));

		Long fromUserId = emoneyUserId; // cần get User ra
		Long toUserId = vitapayUserId; // cần get User ra
		Long userFee = 0L; // fee user chịu
		Long merchantFee = 0L; // fee merchant chịu
		String method = Method.QRCODE_VA.name();
		Long orderAmount = order.getAmount();

		// tính toán fee
		// 1. tìm cấu hình theo kênh thanh toán
		TemplateSettingVO templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(method,
				orderAmount, order.getChannel());
		if (templateSettingVO != null) {
			userFee = paymentServiceClient.getFeeFromTemplateSettingForUser(templateSettingVO, orderAmount);
			merchantFee = paymentServiceClient.getFeeFromTemplateSettingForMerchant(templateSettingVO, orderAmount);
		}

		String feeType = userFee > 0 ? FeeType.SENDER.name() : FeeType.FREE.name(); // dựa theo cấu hình fee
		String transferType = TransferType.INSTANT.name();
		String type = order.getType();
		String orderChannel = order.getChannel();

		// Khởi tạo transient objects
		final Transaction transaction = new Transaction(
				new TransactionCreateRequest(order.getId(), request.getBankCode(), orderChannel, fromUserId, toUserId,
						orderAmount, userFee, feeType, transferType, TransactionStatus.CREATED, method, type, null));

		Transaction merchantFeeTransaction = merchantFee > 0
				? new Transaction(new TransactionCreateRequest(order.getId(), request.getBankCode(), orderChannel,
						channelUser.getId(), vitapayUserId, merchantFee, 0L, FeeType.FREE.name(), transferType,
						TransactionStatus.CREATED, method, TransactionType.FEE.name(), transaction.getId()))
				: null;

		Date date = new Date();
		final Payment payment = new Payment(transaction);
		payment.setStatus(PaymentStatus.VA_QRCODE_CREATE_PENDING);
		String requestId = java.util.UUID.randomUUID().toString();
		requestId = emoneyPrefixQrcode + Utils.generateTransactionCode(10);
		payment.setAuthorizationId(requestId);
		payment.setPayerEmail(request.getEmail());
		payment.setPayerPhone(request.getPhone());
		payment.setPayerIdentity(request.getIdNo());
		payment.setPayerId(order.getPayerId());
		payment.setCreateDate(date);
		payment.setUpdateDate(date);

		QRCodeResource qrCodeResource = new QRCodeResource();
		qrCodeResource.setOrderId(order.getId());
		qrCodeResource.setAmount(transaction.getAmount() + transaction.getFee());
		qrCodeResource.setResourceId(emoneyPrefixQrcode + Utils.generateTransactionCode(10));
		qrCodeResource.setRequestId(requestId);
		qrCodeResource.setIssuerId(request.getBankCode().toUpperCase());
		qrCodeResource.setMemo("");
		qrCodeResource.setIdNo(request.getIdNo());
		qrCodeResource.setFullname("PAYTECH " + order.getChannel().toUpperCase());
		qrCodeResource.setEmail(request.getEmail());
		qrCodeResource.setPhoneNumber(request.getPhone());
		qrCodeResource.setCreatedTime(date);
		qrCodeResource.setUpdatedTime(date);

		// Persist objects
		try {
			// @formatter:off
			transactionalExecutorService.transactionalExecute(
					paymentCommander.doPersistTransaction(transaction),
					new NamedCommand("Set id payment & merchant fee", () -> {
						payment.setId(transaction.getId());
						qrCodeResource.setPaymentId(transaction.getId());
						if(merchantFeeTransaction != null) {
							merchantFeeTransaction.setParentId(transaction.getId());
						}
					}),
					paymentCommander.doPersistPayment(payment),
					merchantFeeTransaction != null ? paymentCommander.doPersistTransaction(merchantFeeTransaction) : Command.skip("Tạo merchant fee Transaction"),
					doPersistQRCodeResource(qrCodeResource)
			);
			// @formatter:on
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw new RestException(CommonCode.SYSTEM_ERROR, "Lỗi trong quá trình khởi tạo thanh toán.");
		}

		/**
		 * Gọi sang EMoney tạo QRCode và VA
		 */
		int qrCodeExpiryTime = templateSettingVO.getTemplateMerchantMapping().getQrCodeExpiryTime();
		QRCodeEMoneyResponse responseEMoney = emoneyServiceClient.requestQRCodeVA(qrCodeResource, qrCodeExpiryTime);

		if (responseEMoney == null || !responseEMoney.getCode().equals("SUC")
				|| responseEMoney.getResources().isEmpty()) {
			logger.error("Lỗi khi tạo QR Code.");
		// @formatter:off
			transactionalExecutorService.transactionalExecute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.VA_CREATE_FAILED),
					paymentCommander.doUpdateTransactionStatus(transaction, TransactionStatus.FAILED),
					doPersistQRCodeResource(qrCodeResource)
			);
			// @formatter:on
			throw new RestException(PaymentCode.VA_CREATE_FAILED,
					"Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
		}

		logger.info("Khởi tạo VA_QRCode thành công! Cập nhật trạng thái payment > VA_QRCODE_CREATED_SUCCESS");
		qrCodeResource.setAccountNumber(responseEMoney.getResources().get(0).getAccountNumber());
		// @formatter:off
		transactionalExecutorService.transactionalExecute(
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.VA_QRCODE_CREATED_SUCCESS),
				doPersistQRCodeResource(qrCodeResource)
		);
		// @formatter:on

		// NOTE : Tạm bỏ discount khi dùng VA
		order.setDiscount(null);

		// @formatter:off
		transactionalExecutorService.transactionalExecute(
				orderCommander.doPersistOrder(order)
		);
		// @formatter:on

		LocalDateTime currentDateTime = LocalDateTime.now();
		LocalDateTime newDateTime = currentDateTime
				.plusMinutes(templateSettingVO.getTemplateMerchantMapping().getOperationExpiryTime());
		date = Date.from(newDateTime.atZone(ZoneId.systemDefault()).toInstant());
		responseEMoney.setOperationExpiryDateTime(date);
		responseEMoney.setOperationExpiryTime(templateSettingVO.getTemplateMerchantMapping().getOperationExpiryTime());
		responseEMoney.setTransaction(transaction);
		return responseEMoney;
	}

	// ------------------------- COMMAND -------------------------
	/**
	 * Persist qrCodeResource
	 */
	private NamedCommand doPersistQRCodeResource(QRCodeResource qrCodeResource) {
		return new NamedCommand("Persist QrCodeResource", () -> {
			qrCodeResourceService.save(qrCodeResource);
		});
	}

	/**
	 * Check mã FT có bị duplicate request không
	 * 
	 * @params refId : Transaction Id IPN Emoney
	 * @throws : FailedResultRestException Lỗi khi xuất hiện 2 mã trên cùng 1 order
	 */
	// @formatter:off
	private NamedCommand doCheckPaymentDuplicate(String refId, String orderId) {
		return new NamedCommand("Check payment duplicate ipn", () -> {
			int rs = paymentService.countPaymentByRefIdAndOrderId(refId, orderId, null);
			if (rs > 1) {
				throw new FailedResultRestException(WalletCode.DUPLICATE_REQUEST, "Trùng mã giao dịch, vui lòng kiểm tra lại!");
			}
		});
	}
	// @formatter:on
}
