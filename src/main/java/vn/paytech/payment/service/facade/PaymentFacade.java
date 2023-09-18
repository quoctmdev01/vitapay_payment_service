package vn.paytech.payment.service.facade;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import lombok.AllArgsConstructor;
import lombok.Data;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.client.EMoneyServiceClient;
import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.client.VitapayWalletApiServiceClient;
import vn.paytech.payment.common.Command;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.MerchantCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JCode.WalletCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.FormatType;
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
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.io.TransactionCreateRequest;
import vn.paytech.payment.io.emoney.QRCodeEMoneyResponse;
import vn.paytech.payment.io.emoney.QRCodeRequest;
import vn.paytech.payment.io.emoney.QRCodeVAIPNRequest;
import vn.paytech.payment.io.vitapay.ApprovePaymentResponse;
import vn.paytech.payment.service.InvoiceService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.QRCodeResourceService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.TransactionalExecutorService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.WalletService;
import vn.paytech.payment.utils.Utils;

@Service
public class PaymentFacade {

	private static final Logger logger = LoggerFactory.getLogger(PaymentFacade.class);

	private final PaymentService paymentService;
	private final TransactionService transactionService;
	private final UserService userService;
	private final OrderService orderService;
	private final WalletService walletService;
	private final InvoiceService invoiceService;
	private final QRCodeResourceService qrCodeResourceService;
	private final EMoneyServiceClient emoneyServiceClient;
	private final VitapayWalletApiServiceClient vitapayServiceClient;
	private final PaymentServiceClient paymentServiceClient;
	private final TransactionalExecutorService transactionalExecutorService;
	private final CoreChannelFactory coreChannelFactory;

	@Value("${emoney.api.prefixQrCode}")
	protected String emoneyPrefixQrcode;

	@Value("${vitapay-wallet-service.emoney-user}")
	protected Long emoneyUserId;

	@Value("${vitapay-wallet-service.vitapay-user}")
	protected Long vitapayUserId;

	// @formatter:off
	public PaymentFacade(
				PaymentService paymentService, 
				TransactionService transactionService,
				UserService userService,
				OrderService orderService, 
				WalletService walletService, 
				InvoiceService invoiceService,
				QRCodeResourceService qrCodeResourceService,
				EMoneyServiceClient emoneyServiceClient,
				VitapayWalletApiServiceClient vitapayServiceClient,
				PaymentServiceClient paymentServiceClient,
				TransactionalExecutorService transactionalExecutorService,
				CoreChannelFactory coreChannelFactory) {
		this.paymentService = paymentService;
		this.transactionService = transactionService;
		this.userService = userService;
		this.orderService = orderService;
		this.walletService = walletService;
		this.invoiceService = invoiceService;
		this.qrCodeResourceService = qrCodeResourceService;
		this.emoneyServiceClient = emoneyServiceClient;
		this.vitapayServiceClient = vitapayServiceClient;
		this.paymentServiceClient = paymentServiceClient;
		this.transactionalExecutorService = transactionalExecutorService;
		this.coreChannelFactory = coreChannelFactory;
	}
	// @formatter:on

	// -------------------------QR CODE VA IPN-------------------------
	// @formatter:off
	public Order qrCodeVaIPN(QRCodeVAIPNRequest request) throws RestException, Exception {
		// @formatter:on

		// lôi transaction lên
		Transaction parentTransaction = transactionService.findById(request.getMappingId());

		// lôi payment lên
		Payment payment = paymentService.findById(request.getMappingId());

		QRCodeResource qrCodeResource = qrCodeResourceService
				.findQRCodeResource(payment.getId(), request.getResourceId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND,
						"Không tìm thấy payment với mapping id và resource id."));

		// lôi order lên
		Order order = orderService.findById(payment.getOrderId());

		logger.info("Đã lấy liệu, đang kiểm tra.");

		if (StringUtils.hasText(payment.getRefId())) {
			ServiceResponseCode errorCode = null;
			String errorMessage = null;

			if (payment.getRefId().equals(request.getTransactionId())) {
				errorCode = WalletCode.DUPLICATE_REQUEST;
				errorMessage = "Trùng mã giao dịch, vui lòng kiểm tra lại!";
				logger.warn("DUPLICATE_REQUEST");
			} else {
				errorCode = WalletCode.DUPLICATE_PAYMENT;
				errorMessage = "Thanh toán nhiều lần, vui lòng kiểm tra lại!";
				logger.warn("DUPLICATE_PAYMENT");
			}

			// notify cho merchant
			CoreChannel channelOrder = coreChannelFactory.createCoreChannel(order.getChannel());
			channelOrder.doPushNotify(errorCode.getCode(), errorMessage);

			throw new RestException(errorCode);
		}

		if (order.getStatus().equals(OrderStatus.APPROVED.name())) {
			logger.warn("Đơn hàng đã hoàn thành, không được phép thực hiện lại");
			throw new RestException(OrderCode.ORDER_STATUS_APPROVED,
					"Đơn hàng đã hoàn thành, không được phép thực hiện lại");
		}

		/**
		 * kiểm tra amount do emoney truyền về có khớp với tổng tiền thanh toán của user
		 * khi khởi tạo giao dịch cha không Nếu không, cập nhật trạng thái payment về
		 * AMOUNT_INVALID, thông báo cho merchant ??? to-do
		 */
		if (request.getAmount() != (parentTransaction.getAmount() + parentTransaction.getFee())) {
			logger.warn("Request amount != parent transaction amount. Payment -> AMOUNT_INVALID");

			payment.setStatus(PaymentStatus.AMOUNT_INVALID);
			payment = paymentService.save(payment);

			// notify cho merchant
			CoreChannel channelOrder = coreChannelFactory.createCoreChannel(order.getChannel());

			ServiceResponseCode errorCode = PaymentCode.AMOUNT_INVALID;
			String errorMessage = "Số tiền không khớp, vui lòng kiểm tra lại!";

			channelOrder.doPushNotify(errorCode.getCode(), errorMessage);

			throw new RestException(errorCode, errorMessage);
		}

		switch (request.getStatus()) {
		case "SUC":
		case "WOR":
			break;
		default:
			throw new RestException(PaymentCode.PAYMENT_STATUS_INVALID,
					"Trạng thái IPN không hợp lệ : " + request.getStatus());
		}

		if (!request.getAccountNumber().equals(qrCodeResource.getAccountNumber())) {
			throw new RestException(MerchantCode.MERCHANT_CODE_INVALID, "Số tài khoản không hợp lệ.");
		}

		emoneyServiceClient.verifyChecksumIPN(request, qrCodeResource);

		List<BillData> listBillIds = orderService.getBills(order).stream().map(BillData::new)
				.collect(Collectors.toList());

		if (listBillIds.size() < 1) {
			logger.warn("Không tìm thấy hóa đơn.");
			throw new RestException(OrderCode.BILL_NOT_FOUND, "Không tìm thấy hóa đơn");
		}

		payment.setRefId(request.getTransactionId());
		qrCodeResource.setTransactionId(request.getTransactionId());

		// @formatter:off
		transactionalExecutorService.transactionalExecute(
				doPersistPayment(payment),
				doPersistQRCodeResource(qrCodeResource)
		);
		// @formatter:on

		switch (PaymentStatus.valueOf(payment.getStatus())) {
		case VA_QRCODE_CREATED_SUCCESS:
		case AMOUNT_INVALID:
			// @formatter:off
			transactionalExecutorService.transactionalExecute(
					// Persist event
					doProcessMoney(parentTransaction, payment, order),
					doCreateInvoiceAndTransaction(listBillIds, parentTransaction, order, Method.QRCODE_VA.name())
			);
			// @formatter:on
			break;
		case APPROVED:
			Transaction transaction = null;
			Invoice invoice = null;
			for (BillData billData : listBillIds) {
				invoice = invoiceService
						.findInvoice(billData.getBill().getOrDefault(FormatType.BILLID.name(), null).toString(),
								order.getId(), null)
						.orElseThrow(() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND,
								"Không tìm thấy giao dịch"));

				transaction = transactionService.findById(invoice.getId());
				billData.setInvoice(invoice);
				billData.setTransaction(transaction);
			}
			break;
		default:
			logger.warn("Payment status invalid : {}", payment.getStatus());
			throw new RestException(PaymentCode.PAYMENT_STATUS_INVALID);
		}

		// Gach bill

		for (BillData billData : listBillIds) {
			Transaction transaction = billData.getTransaction();

			switch (TransactionStatus.valueOf(transaction.getStatus())) {
			case APPROVED:
				continue;
			case PROCESSING:
				transactionalExecutorService.transactionalExecute(doPendingInvoice(transaction.getId()));
			case PENDING:
				// @formatter:off
				transactionalExecutorService.transactionalExecute(
						doApproveInvoice(transaction, payment, order)
				);
				// @formatter:on
				break;
			default:
				throw new RestException(TransactionCode.TRANSACTION_STATUS_INVALID);
			}
		}

		if (OrderStatus.valueOf(order.getStatus()) != OrderStatus.APPROVED) {
			order.setStatus(OrderStatus.APPROVED);
			order = orderService.save(order);
		}

		CoreChannel channelOrder = coreChannelFactory.createCoreChannel(order.getChannel());
		channelOrder.setTransaction(parentTransaction);
		channelOrder.setOrder(order);
		channelOrder.doApprove();

		return order;
	}

	/**
	 * Xử lý tiền giao dịch cha & giao dịch thu phí merchant.
	 * <ul>
	 * <li>Payment Status -> APPROVED
	 * <li>Order Status -> PENDING
	 * </ul>
	 */
	private Command doProcessMoney(final Transaction parentTransaction, final Payment payment, final Order order) {
		return () -> {
			logger.info("Đang process money parent transaction, payment : {}", payment.getId());
			Date date = new Date();

			// xử lý tiền nong trong giao dịch cha
			walletService.processMoney(parentTransaction);

			// lôi giao dịch con lên nếu có để xử lý
			List<Transaction> childTransactions = transactionService.findByParentId(parentTransaction.getId());
			if (childTransactions.size() > 0) {
				/**
				 * Thu tiền gd con: gd thu phí merchant
				 */
				for (Transaction childTransaction : childTransactions) {
					walletService.processMoney(childTransaction);
					if (transactionService.updateTransactionStatus(childTransaction.getId(),
							TransactionStatus.APPROVED) != 1) {
						throw new RestException(CommonCode.SYSTEM_ERROR, "Có lỗi xảy ra khi xử lý giao dịch.");
					}
					childTransaction.setStatus(TransactionStatus.APPROVED);
					childTransaction.setUpdateDate(date);
				}
			}

			// update giao dịch cha sang thành công
			parentTransaction.setStatus(TransactionStatus.APPROVED);
			parentTransaction.setUpdateDate(date);
			if (transactionService.updateTransactionStatus(parentTransaction.getId(),
					TransactionStatus.APPROVED) != 1) {
				throw new RestException(CommonCode.SYSTEM_ERROR, "Có lỗi xảy ra khi xử lý giao dịch.");
			}

			payment.setStatus(PaymentStatus.APPROVED);
			payment.setUpdateDate(date);
			order.setStatus(OrderStatus.PENDING);
			order.setUpdateDate(date);

			paymentService.save(payment);
			orderService.save(order);
		};
	}

	/**
	 * Khởi tạo Invoice & Transaction với nhà cung cấp
	 */
	private Command doCreateInvoiceAndTransaction(final List<BillData> listBill, final Transaction parentTransaction,
			final Order order, final String method) {
		return () -> {
			logger.info("Đang create {} childTransaction và Invoice với payment id : {}", listBill.size(),
					parentTransaction.getId());
			Transaction childTransaction = null;

			String orderType = order.getType();
			String parentId = parentTransaction.getId();

			Long fromUserId = parentTransaction.getToUserId();
			Long toUserId = order.getMerchantId();
			Long fee = 0L; // cần tính toán fee ???
			String feeType = FeeType.FREE.name(); // dựa theo cấu hình fee
			String transferType = TransferType.INSTANT.name();

			for (BillData billData : listBill) {
				long billAmount = Long.parseLong(billData.getBill().get(FormatType.CURRENCY.name()).toString());
				// tạo pending transaction
				childTransaction = transactionService.create(new TransactionCreateRequest(order.getId(),
						parentTransaction.getBankCode(), order.getChannel(), fromUserId, toUserId, billAmount, fee,
						feeType, transferType, TransactionStatus.PROCESSING, method, orderType, parentId));

				// tạo pending invoice
				Invoice invoice = new Invoice(childTransaction, order);
				invoice.setStatus(InvoiceStatus.PROCESSING);
				invoice.setBillId(billData.getBill().getOrDefault(FormatType.BILLID.name(), null).toString());
				invoice = invoiceService.save(invoice);
				billData.setTransaction(childTransaction);
				billData.setInvoice(invoice);
			}
		};
	}

	/**
	 * Process money transaction & gọi sang ProviderGW
	 */
	private Command doApproveInvoice(final Transaction transaction, final Payment payment, final Order order) {
		return () -> {
			logger.info("Đang approve invoice : {}", transaction.getId());
//			int rs = transactionService.updateTransactionStatus(transaction.getStatus(), TransactionStatus.APPROVED);
//			if (rs != 1) {
//				// TODO : throw lỗi
//				throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED.code, "Cập nhật trạng thái thất bại");
//			}
//			walletService.processMoney(transaction);

			ApprovePaymentResponse response = vitapayServiceClient.approvePayment(payment);
			if (response == null) {
				throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT,
						"Lỗi khi thực hiện giao dịch xóa nợ!. NCC phản hồi NULL. Cần tra soát lại với NCC: "
								+ order.getProvider().getName() + " - " + transaction.getId());
			}
			if (!response.getStatus().equals(CommonCode.OK.getCode())) {
				throw new RestException(response.getStatus(), response.getMessage());
			}
		};
	}

	/**
	 * Chuyển trạng thái invoice và transaction -> PENDING để chuẩn bị gọi sang
	 * ProviderGW
	 */
	private Command doPendingInvoice(final String id) {
		return () -> {
			logger.info("Đang set status pending invoice & transaction id : {}", id);
			invoiceService.updateInvoiceStatus(id, InvoiceStatus.PENDING);
			transactionService.updateTransactionStatus(id, TransactionStatus.PENDING);
		};
	}

	private Command doPersistPayment(Payment payment) {
		return () -> {
			logger.info("Đang persist payment");
			paymentService.save(payment);
		};
	}

	private Command doPersistQRCodeResource(QRCodeResource qrCodeResource) {
		return () -> {
			logger.info("Đang persist qrCodeResource");
			qrCodeResourceService.save(qrCodeResource);
		};
	}

	// -------------------------QR CODE REQUEST-------------------------

	public QRCodeEMoneyResponse qrCodeRequest(String channel, QRCodeRequest request) throws Exception {
		Order order = orderService.findById(request.getOrderId());

		if (order.getStatus().equals(OrderStatus.APPROVED.name())) {
			throw new RestException(CommonCode.SYSTEM_ERROR, "Đơn hàng đã được thanh toán, không thể tạo mã nộp tiền.");
		}

		User channelUser = userService.findByUserName(order.getChannel().toUpperCase());
		if (channelUser == null) {
			throw new RestException(CommonCode.SYSTEM_ERROR, "Không tìm thấy thông tin merchant");
		}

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
		Transaction transaction = new Transaction(
				new TransactionCreateRequest(order.getId(), request.getBankCode(), orderChannel, fromUserId, toUserId,
						orderAmount, userFee, feeType, transferType, TransactionStatus.CREATED, method, type, null));

		Transaction merchantFeeTransaction = merchantFee > 0
				? new Transaction(new TransactionCreateRequest(order.getId(), request.getBankCode(), orderChannel,
						channelUser.getId(), vitapayUserId, merchantFee, 0L, FeeType.FREE.name(), transferType,
						TransactionStatus.CREATED, method, TransactionType.FEE.name(), transaction.getId()))
				: null;

		Date date = new Date();
		Payment payment = new Payment(transaction);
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
				createPayment(transaction, merchantFeeTransaction, payment, qrCodeResource)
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

		if (responseEMoney == null) {
			payment.setStatus(PaymentStatus.VA_CREATE_FAILED);
			payment = paymentService.save(payment);

			transaction.setStatus(TransactionStatus.FAILED);
			transaction = transactionService.save(transaction);
			qrCodeResourceService.save(qrCodeResource);
			throw new RestException(PaymentCode.VA_CREATE_FAILED,
					"Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
		}

		qrCodeResource.setAccountNumber(responseEMoney.getResources().get(0).getAccountNumber());
		qrCodeResourceService.save(qrCodeResource);

		// xử lý các trường hợp lỗi
		if (!responseEMoney.getCode().equals("SUC")) {
			switch (responseEMoney.getCode()) {
			case "???":
				logger.error("Lỗi khi tạo VA...");

				payment.setStatus(PaymentStatus.VA_CREATE_FAILED);
				payment = paymentService.save(payment);

				transaction.setStatus(TransactionStatus.FAILED);
				transaction = transactionService.save(transaction);

				throw new RestException(PaymentCode.VA_CREATE_FAILED,
						"Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
			case "????":
				logger.error("Lỗi khi tạo QRCode...");

				payment.setStatus(PaymentStatus.QRCODE_CREATE_FAILED);
				payment = paymentService.save(payment);

				transaction.setStatus(TransactionStatus.FAILED);
				transaction = transactionService.save(transaction);

				throw new RestException(PaymentCode.QRCODE_CREATE_FAILED,
						"Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");

			default:
				throw new RestException(PaymentCode.QRCODE_CREATE_FAILED,
						"Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
			}

		} else {
			if (responseEMoney.getResources().size() < 1) {
				throw new RestException(PaymentCode.QRCODE_CREATE_FAILED,
						"Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
			}
		}

		// khởi tạo payment + transaction thành công, khởi tạo VA và QRCode thành công
		logger.info("Khởi tạo VA_QRCode thành công! Cập nhật trạng thái payment > VA_QRCODE_CREATED_SUCCESS");
		payment.setStatus(PaymentStatus.VA_QRCODE_CREATED_SUCCESS);
		payment = paymentService.save(payment);

		// tạm bỏ discount khi dùng VA
		order.setDiscount(null);
		order = orderService.save(order);

		LocalDateTime currentDateTime = LocalDateTime.now();
		LocalDateTime newDateTime = currentDateTime
				.plusMinutes(templateSettingVO.getTemplateMerchantMapping().getOperationExpiryTime());
		date = Date.from(newDateTime.atZone(ZoneId.systemDefault()).toInstant());
		responseEMoney.setOperationExpiryDateTime(date);
		responseEMoney.setOperationExpiryTime(templateSettingVO.getTemplateMerchantMapping().getOperationExpiryTime());
		responseEMoney.setTransaction(transaction);
		return responseEMoney;
	}

	/**
	 * Khởi tạo gd cha & gd thu phí merchant & payment
	 */
	private Command createPayment(final Transaction transaction, final Transaction merchantFeeTransaction,
			final Payment payment, final QRCodeResource qrCodeResource) {
		return () -> {
			logger.info("Đang thực hiện khởi tạo payment");
			transactionService.save(transaction);
			payment.setId(transaction.getId());
			paymentService.save(payment);

			if (merchantFeeTransaction != null) {
				merchantFeeTransaction.setParentId(transaction.getId());
				transactionService.save(merchantFeeTransaction);
			}
			qrCodeResource.setPaymentId(payment.getId());
			qrCodeResourceService.save(qrCodeResource);
		};
	}

}

@Data
@AllArgsConstructor
class BillData {

	private Map<String, Object> bill;

	private Invoice invoice;

	private Transaction transaction;

	public BillData(Map<String, Object> bill) {
		this.bill = bill;
	}

}