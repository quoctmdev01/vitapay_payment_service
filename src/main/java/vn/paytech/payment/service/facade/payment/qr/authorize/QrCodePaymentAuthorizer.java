package vn.paytech.payment.service.facade.payment.qr.authorize;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.client.EMoneyServiceClient;
import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.QRCodeResource;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.io.emoney.QRCodeEMoneyResponse;
import vn.paytech.payment.io.emoney.QRCodeRequest;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.QRCodeResourceService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.OrderCommander;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;
import vn.paytech.payment.service.facade.fee.io.CalculatePaymentFee;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.Utils;

@RequiredArgsConstructor
@Component
public class QrCodePaymentAuthorizer {

	private static final Logger logger = LoggerFactory.getLogger(QrCodePaymentAuthorizer.class);

	protected final OrderService orderService;
	protected final UserService userService;
	protected final QRCodeResourceService qrCodeResourceService;
	
	protected final EMoneyServiceClient emoneyServiceClient;
	protected final PaymentServiceClient paymentServiceClient;
	
	protected final PaymentFeeFacade paymentFeeFacade;
	protected final CommandExecutorService commandExecutorService;
	protected final PaymentCommander paymentCommander;
	protected final OrderCommander orderCommander;

	@Value("${vitapay-wallet-service.emoney-user}")
	protected Long emoneyUserId;

	@Value("${vitapay-wallet-service.vitapay-user}")
	protected Long vitapayUserId;

	@Value("${emoney.api.prefixQrCode}")
	protected String emoneyPrefixQrcode;

	public QRCodeEMoneyResponse authorize(QRCodeRequest request) throws Exception {
		// @formatter:off - Truy vấn & Validate
		Order order = orderService.findById(request.getOrderId());
		User channelUser = userService.findByUserName(order.getChannel().toUpperCase()).orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy thông tin merchant"));
		TemplateSettingVO templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(Method.QRCODE_VA.name(), order.getAmount(), order.getChannel());
		String requestId = emoneyPrefixQrcode + Utils.generateTransactionCode(10);

		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED, 
				OrderCode.ORDER_STATUS_INVALID, 
				"Đơn hàng đã được thanh toán, không thể tạo mã nộp tiền."
		);
		// @formatter:on

		// @formatter:off - Khởi tạo
		Date date = new Date();
		
		// NOTE : Tạm bỏ discount khi dùng VA
		order.setDiscount(null);
		Long discountAmount = 0l;
		
		CalculatePaymentFee calculatePaymentFee = paymentFeeFacade.calculatePaymentFee(order.getAmount(), discountAmount, Method.CARD.name(), order.getChannel());
		Transaction parentTransaction = initParentTransaction(order, calculatePaymentFee, request.getBankCode(), date);
		Transaction merchantFeeTransaction = initMerchantFeeTransaction(order, parentTransaction, calculatePaymentFee, channelUser, date);
		Payment payment = initPayment(order, parentTransaction, request, requestId, date);
		QRCodeResource qrCodeResource = initQrCodeResource(order, payment, request, requestId, date);
		// @formatter:on

		// @formatter:off - Persist Payment & Transaction
		try {
			commandExecutorService.transactionalExecute(
					paymentCommander.doPersistTransaction(parentTransaction),
					Command.withName("Set id payment & merchant fee").command(() -> {
						payment.setId(parentTransaction.getId());
						qrCodeResource.setPaymentId(parentTransaction.getId());
						if(merchantFeeTransaction != null) {
							merchantFeeTransaction.setParentId(parentTransaction.getId());
						}
						return null;
					}),
					paymentCommander.doPersistPayment(payment),
					merchantFeeTransaction != null ? paymentCommander.doPersistTransaction(merchantFeeTransaction) : Command.skip("Persist Merchant Fee Transaction"),
					doPersistQRCodeResource(qrCodeResource)
			);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw new RestException(CommonCode.SYSTEM_ERROR, "Lỗi trong quá trình khởi tạo thanh toán.");
		}
		// @formatter:on

		// @formatter:off - Gọi sang EMoney tạo QRCode và VA
		int qrCodeExpiryTime = templateSettingVO.getTemplateMerchantMapping().getQrCodeExpiryTime();
		QRCodeEMoneyResponse responseEMoney = emoneyServiceClient.requestQRCodeVA(qrCodeResource, qrCodeExpiryTime);
		if (responseEMoney == null || !responseEMoney.getCode().equals("SUC") || responseEMoney.getResources().isEmpty()) {
			logger.error("Lỗi khi tạo QR Code.");
			commandExecutorService.transactionalExecute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.VA_CREATE_FAILED),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.FAILED),
					doPersistQRCodeResource(qrCodeResource)
			);
			throw new RestException(PaymentCode.VA_CREATE_FAILED, "Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
		}
		// @formatter:on

		// @formatter:off - Khởi tạo VA_QRCode thành công
		qrCodeResource.setAccountNumber(responseEMoney.getResources().get(0).getAccountNumber());
		commandExecutorService.transactionalExecute(
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.VA_QRCODE_CREATED_SUCCESS),
				doPersistQRCodeResource(qrCodeResource),
				orderCommander.doPersistOrder(order)
		);
		LocalDateTime currentDateTime = LocalDateTime.now();
		LocalDateTime newDateTime = currentDateTime.plusMinutes(templateSettingVO.getTemplateMerchantMapping().getOperationExpiryTime());
		date = Date.from(newDateTime.atZone(ZoneId.systemDefault()).toInstant());
		responseEMoney.setOperationExpiryDateTime(date);
		responseEMoney.setOperationExpiryTime(templateSettingVO.getTemplateMerchantMapping().getOperationExpiryTime());
		responseEMoney.setTransaction(parentTransaction);
		// @formatter:on
		
		return responseEMoney;
	}

	/**
	 * Persist qrCodeResource
	 */
	private NamedCommand<Void> doPersistQRCodeResource(QRCodeResource qrCodeResource) {
		return Command.withName("Persist QrCodeResource").command(() -> {
			qrCodeResourceService.save(qrCodeResource);
			return null;
		});
	}

	// ------------------- INIT METHOD -----------------
	protected Transaction initParentTransaction(Order order, CalculatePaymentFee calculatePaymentFee, String bankCode,
			Date date) {
		Transaction parentTransaction = new Transaction();
		parentTransaction.setFromUserId(emoneyUserId);
		parentTransaction.setToUserId(vitapayUserId);
		parentTransaction.setStatus(TransactionStatus.CREATED);
		parentTransaction.setAmount(order.getAmount());
		parentTransaction.setFee(calculatePaymentFee.getUserFee());
		parentTransaction.setDiscount(calculatePaymentFee.getDiscount());
		parentTransaction.setType(TransactionType.PAYMENT.name());
		parentTransaction.setMethod(Method.QRCODE_VA.name());
		parentTransaction.setBankCode(bankCode);
		parentTransaction.setTransferType(TransferType.INSTANT.name());
		parentTransaction.setChannel(order.getChannel());
		parentTransaction.setRefId(order.getId());
		parentTransaction.setCreateDate(date);
		parentTransaction.setUpdateDate(date);
		parentTransaction.setVerifyCount(0);
		parentTransaction
				.setFeeType(calculatePaymentFee.getUserFee() > 0 ? FeeType.SENDER.name() : FeeType.FREE.name());
		return parentTransaction;
	}

	protected Transaction initMerchantFeeTransaction(Order order, Transaction parentTransaction,
			CalculatePaymentFee calculatePaymentFee, User channelUser, Date date) {
		if (calculatePaymentFee.getMerchantFee() <= 0) {
			return null;
		}
		Transaction merchantFeeTransaction = new Transaction();
		merchantFeeTransaction.setFromUserId(channelUser.getId());
		merchantFeeTransaction.setToUserId(vitapayUserId);
		merchantFeeTransaction.setStatus(TransactionStatus.CREATED);
		merchantFeeTransaction.setAmount(calculatePaymentFee.getMerchantFee());
		merchantFeeTransaction.setFee(0l);
		merchantFeeTransaction.setDiscount(0l);
		merchantFeeTransaction.setType(TransactionType.FEE.name());
		merchantFeeTransaction.setMethod(Method.QRCODE_VA.name());
		merchantFeeTransaction.setBankCode(parentTransaction.getBankCode());
		merchantFeeTransaction.setTransferType(TransferType.INSTANT.name());
		merchantFeeTransaction.setChannel(order.getChannel());
		merchantFeeTransaction.setRefId(order.getId());
		merchantFeeTransaction.setCreateDate(date);
		merchantFeeTransaction.setUpdateDate(date);
		merchantFeeTransaction.setVerifyCount(0);
		merchantFeeTransaction.setFee(calculatePaymentFee.getUserFee());
		merchantFeeTransaction
				.setFeeType(calculatePaymentFee.getUserFee() > 0 ? FeeType.SENDER.name() : FeeType.FREE.name());
		return merchantFeeTransaction;
	}

	protected Payment initPayment(Order order, Transaction parentTransaction, QRCodeRequest request, String requestId,
			Date date) {
		Payment payment = new Payment(parentTransaction);
		payment.setOrderId(order.getId());
		payment.setAmount(parentTransaction.getAmount() + parentTransaction.getFee() - parentTransaction.getDiscount());
		payment.setType(parentTransaction.getType());
		payment.setBankCode(parentTransaction.getBankCode());
		payment.setMethod(parentTransaction.getMethod());
		payment.setStatus(PaymentStatus.VA_QRCODE_CREATE_PENDING);
		payment.setAuthorizationId(requestId);
		payment.setPayerEmail(request.getEmail());
		payment.setPayerPhone(request.getPhone());
		payment.setPayerIdentity(request.getIdNo());
		payment.setPayerId(order.getPayerId());
		payment.setCreateDate(date);
		payment.setUpdateDate(date);
		return payment;
	}

	protected QRCodeResource initQrCodeResource(Order order, Payment payment, QRCodeRequest request, String requestId,
			Date date) throws Exception {
		QRCodeResource qrCodeResource = new QRCodeResource();
		qrCodeResource.setOrderId(order.getId());
		qrCodeResource.setAmount(payment.getAmount());
		qrCodeResource.setResourceId(emoneyPrefixQrcode + Utils.generateTransactionCode(10));
		qrCodeResource.setRequestId(requestId);
		qrCodeResource.setIssuerId(payment.getBankCode().toUpperCase());
		qrCodeResource.setMemo("");
		qrCodeResource.setIdNo(request.getIdNo());
		qrCodeResource.setFullname("PAYTECH " + order.getChannel().toUpperCase());
		qrCodeResource.setEmail(request.getEmail());
		qrCodeResource.setPhoneNumber(request.getPhone());
		qrCodeResource.setCreatedTime(date);
		qrCodeResource.setUpdatedTime(date);
		return qrCodeResource;
	}
}
