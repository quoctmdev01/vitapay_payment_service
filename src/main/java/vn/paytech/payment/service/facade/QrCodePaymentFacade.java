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
import vn.paytech.payment.client.SocketServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JCode.WalletCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.QRCodeResource;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailedResultRestException;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.io.TransactionCreateRequest;
import vn.paytech.payment.io.emoney.EmoneyIpnResponse;
import vn.paytech.payment.io.emoney.EmoneyIpnResponseCode;
import vn.paytech.payment.io.emoney.QRCodeEMoneyResponse;
import vn.paytech.payment.io.emoney.QRCodeRequest;
import vn.paytech.payment.io.emoney.QRCodeVAIPNRequest;
import vn.paytech.payment.io.refund.RefundRequest;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.QRCodeResourceService;
import vn.paytech.payment.service.TransactionService;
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
	private final RefundFacade refundFacade;
	private final EMoneyServiceClient emoneyServiceClient;
	private final PaymentServiceClient paymentServiceClient;
	private final SocketServiceClient socketServiceClient;
	private final CommandExecutorService commandExecutorService;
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
				RefundFacade refundFacade,
				EMoneyServiceClient emoneyServiceClient,
				PaymentServiceClient paymentServiceClient,
				SocketServiceClient socketServiceClient,
				CommandExecutorService commandExecutorService,
				CoreChannelFactory coreChannelFactory,
				PaymentCommander paymentCommander,
				OrderCommander orderCommander,
				InvoiceCommander invoiceCommander) {
		this.paymentService = paymentService;
		this.transactionService = transactionService;
		this.userService = userService;
		this.orderService = orderService;
		this.qrCodeResourceService = qrCodeResourceService;
		this.refundFacade = refundFacade;
		this.emoneyServiceClient = emoneyServiceClient;
		this.paymentServiceClient = paymentServiceClient;
		this.socketServiceClient = socketServiceClient;
		this.commandExecutorService = commandExecutorService;
		this.coreChannelFactory = coreChannelFactory;
		this.paymentCommander = paymentCommander;
		this.orderCommander = orderCommander;
		this.invoiceCommander = invoiceCommander;
	}
	// @formatter:on

	// -------------------------QR CODE VA IPN-------------------------
	public EmoneyIpnResponse qrCodeVaIPN(QRCodeVAIPNRequest request) throws Exception {
		Payment payment = null;
		Transaction parentTransaction = null;
		Order order = null;
		CoreChannel channelOrder = null;
		List<Invoice> invoices = null;

		try {
			logger.info("[START] => PAYMENT");
			payment = paymentService.findById(request.getMappingId());
			parentTransaction = transactionService.findById(request.getMappingId());
			order = orderService.findById(payment.getOrderId());

			channelOrder = coreChannelFactory.createCoreChannel(order.getChannel());
			channelOrder.setOrder(order);
			channelOrder.setTransaction(parentTransaction);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.NOF, "Thông tin giao dịch không hợp lệ.");
		}

		// @formatter:off
		try {
			// Thanh toán
			logger.info("[EXECUTE] => PAYMENT");
			invoices = approvePayment(request, order, payment, parentTransaction, channelOrder);
		} catch (RestException e) {
			logger.error(e.getMessage(), e);
			commandExecutorService.asyncExecute(
					e.getStatus().equals(PaymentCode.OVERDUE_PAYMENT.getCode()) ? Command.skip("Request redirect socket") : doPushRedirectNotifi(getSocketCodeByErrorCode(e.getStatus()), e.getMessage(), order, parentTransaction.getId(), request.getAmount(), payment.getMethod())
			);
			return emoneyServiceClient.responseEmoney(e.getStatus(), e.getMessage());
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			commandExecutorService.asyncExecute(
					doPushRedirectNotifi(PaymentResultCode.FAILED, "Hệ thống đang bận, hãy thử lại sau.", order, parentTransaction.getId(), request.getAmount(), payment.getMethod())
			);
			return new EmoneyIpnResponse(EmoneyIpnResponseCode.BUS, EmoneyIpnResponseCode.BUS.name());
		}
		// @formatter:on

		// @formatter:off
		logger.info("[START] => PAY BILL");
		commandExecutorService.asyncExecute(
				invoiceCommander.doApproveInvoices(invoices, payment),
				doApproveOrderChannel(channelOrder, order.getChannel())
		);
		// Điều hướng user
		commandExecutorService.asyncExecute(
				doPushRedirectNotifi(PaymentResultCode.OK, "Thanh toán thành công.", order, parentTransaction.getId(), request.getAmount(), payment.getMethod())
		);
		// @formatter:on
		return new EmoneyIpnResponse(EmoneyIpnResponseCode.SUC, EmoneyIpnResponseCode.SUC.name());

	}

	public List<Invoice> approvePayment(QRCodeVAIPNRequest request, Order order, Payment payment,
			Transaction parentTransaction, CoreChannel channelOrder) throws RestException, Exception {
		QRCodeResource qrCodeResource = qrCodeResourceService
				.findQRCodeResource(payment.getId(), request.getResourceId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND,
						"Không tìm thấy payment với mapping id và resource id."));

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
				
				
				// @formatter:on
			} catch (FailedResultRestException e) {
				errorCode = WalletCode.DUPLICATE_REQUEST;
				errorMessage = "Trùng mã giao dịch, vui lòng kiểm tra lại!";
			}
			// NOTE : tạm bỏ notify cho merchant
			// channelOrder.doPushNotify(errorCode.getCode(), errorMessage);
			throw new RestException(errorCode, errorMessage);
		}

		// Check payment quá hạn
		if (OrderStatus.valueOf(order.getStatus()) == OrderStatus.TIMEOUT || OrderStatus.valueOf(order.getStatus()) == OrderStatus.QRCODE_TIMEOUT) {
			logger.warn("Order Status TIMEOUT. Payment -> OVERDUE");
			ServiceResponseCode errorCode = PaymentCode.OVERDUE_PAYMENT;
			String errorMessage = "Quá hạn thanh toán!";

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
				invalidPayment.setStatus(PaymentStatus.OVERDUE);
				invalidPayment.setCreateDate(date);
				invalidPayment.setUpdateDate(date);

				invalidTransaction.setAmount(request.getAmount());
				invalidTransaction.setFee(0l);
				invalidTransaction.setStatus(TransactionStatus.PENDING);
				invalidTransaction.setNote("Giao dịch quá hạn thanh toán.");
				invalidTransaction.setCreateDate(date);
				invalidTransaction.setUpdateDate(date);

				logger.warn("Đang process overdue payment.");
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
						doCreateRequestRefund(invalidPayment, order)
				);
				// @formatter:on
			} catch (FailedResultRestException e) {
				errorCode = WalletCode.DUPLICATE_REQUEST;
				errorMessage = "Trùng mã giao dịch, vui lòng kiểm tra lại!";
			}
			// NOTE : tạm bỏ notify cho merchant
			// channelOrder.doPushNotify(errorCode.getCode(), errorMessage);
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
					commandExecutorService.transactionalExecute(
							paymentCommander.doPersistTransaction(invalidTransaction),
							Command.withName("Set duplicate payment id với transaction id.").command(() -> {
								invalidPayment.setId(invalidTransaction.getId());
								return null;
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
		if (!request.getAccountNumber().equals(qrCodeResource.getAccountNumber())) {
			logger.warn(
					"Request QR IPN AccountNumber ({}) != QRCodeResource AccountNumber ({}). Payment -> IPN_ACCOUNT_NUMBER_INVALID",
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
			commandExecutorService.transactionalExecute(
					paymentCommander.doPersistTransaction(transaction),
					Command.withName("Set id payment & merchant fee").command(() -> {
						payment.setId(transaction.getId());
						qrCodeResource.setPaymentId(transaction.getId());
						if(merchantFeeTransaction != null) {
							merchantFeeTransaction.setParentId(transaction.getId());
						}
						return null;
					}),
					paymentCommander.doPersistPayment(payment),
					merchantFeeTransaction != null ? paymentCommander.doPersistTransaction(merchantFeeTransaction) : Command.skip("Persist Merchant Fee Transaction"),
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
			commandExecutorService.transactionalExecute(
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
		commandExecutorService.transactionalExecute(
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.VA_QRCODE_CREATED_SUCCESS),
				doPersistQRCodeResource(qrCodeResource)
		);
		// @formatter:on

		// NOTE : Tạm bỏ discount khi dùng VA
		order.setDiscount(null);

		// @formatter:off
		commandExecutorService.transactionalExecute(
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
				throw new FailedResultRestException(WalletCode.DUPLICATE_REQUEST, "Trùng mã giao dịch, vui lòng kiểm tra lại!");
			}
			return null;
		});
		// @formatter:on
	}

	private NamedCommand<Void> doApproveOrderChannel(CoreChannel channelOrder, String channel) {
		// @formatter:off
		return Command.withName("Channel " + channel + " approve.").command(() -> {
			try {
				channelOrder.doApprove();
			} catch (Exception e) {
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
			return null;
		});
		// @formatter:on
	}

	private NamedCommand<Void> doPushRedirectNotifi(PaymentResultCode resultCode, String message, Order order,
			String transactionId, long amount, String method) {
		// @formatter:off
		return Command.withName("Request socket service.").command(() -> {
			socketServiceClient.redirectUser(resultCode, message, order, transactionId, amount, method);
			return null;
		});
		// @formatter:on
	}

	private NamedCommand<Void> doCreateRequestRefund(Payment payment, Order order) {
		// @formatter:off
		return Command.withName("Request Refund.").command(() -> {
			try {
				TransactionRefundRequest refundRequest = refundFacade.requestRefundTransaction(new RefundRequest(null, payment.getId(), payment.getAmount(), TransactionRefundType.REFUND_ONLY.name(), null, 99, null, null, "Giao dịch hết hạn thanh toán."), order.getChannel());
				refundFacade.confirmRefundTransaction(new RefundRequest(refundRequest.getId()), order.getChannel());
			} catch (Exception e) {
				logger.info(e.getMessage(), e);
			}
			return null;
		});
		// @formatter:on
	}

	private PaymentResultCode getSocketCodeByErrorCode(String errorCode) {
		switch (errorCode) {
		case "000":
			return PaymentResultCode.OK;
		case "2012":
			return PaymentResultCode.AMOUNT_INVALID;
		case "2016":
			return PaymentResultCode.OVERDUE_PAYMENT;
		default:
			break;
		}
		return PaymentResultCode.FAILED;
	}
}
