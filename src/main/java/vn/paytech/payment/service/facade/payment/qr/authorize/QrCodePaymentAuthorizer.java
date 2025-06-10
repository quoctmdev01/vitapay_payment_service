package vn.paytech.payment.service.facade.payment.qr.authorize;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.client.EMoneyServiceClient;
import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.QRCodeResource;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.io.emoney.QRCodeEMoneyResponse;
import vn.paytech.payment.io.emoney.QRCodeRequest;
import vn.paytech.payment.service.QRCodeResourceService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.service.facade.payment.DefaultPaymentProcessor;
import vn.paytech.payment.service.facade.payment.qr.router.QrCodeIssuerRouter;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.Utils;

@RequiredArgsConstructor
@Component
public class QrCodePaymentAuthorizer extends DefaultPaymentProcessor {

	private static final Logger logger = LoggerFactory.getLogger(QrCodePaymentAuthorizer.class);

	protected final QRCodeResourceService qrCodeResourceService;
	protected final QrCodeIssuerRouter qrCodeIssuerRouter;

	protected final EMoneyServiceClient emoneyServiceClient;
	protected final PaymentServiceClient paymentServiceClient;

	@Value("${vitapay-wallet-service.emoney-user}")
	protected Long emoneyUserId;

	@Value("${vitapay-wallet-service.vitapay-user}")
	protected Long vitapayUserId;

	@Value("${emoney.api.prefixQrCode}")
	protected String emoneyPrefixQrcode;

	protected User providerAccount;
	
	@PostConstruct
	private void init() {
		providerAccount = userService.findByUserName("emoney").orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy thông tin provider"));
	}
	
	public QRCodeEMoneyResponse authorize(QRCodeRequest request) throws Exception {
		// @formatter:off - Init
		Order order;
		User channelAccount; 
		TemplateSettingVO templateSettingVO; 
		String requestId;
		String issuerId;
		CalculateFeeData calculatePaymentFee;
		long discountAmount;
		// @formatter:on

		// @formatter:off
		order = orderService.findById(request.getOrderId());
		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED, 
				OrderCode.ORDER_STATUS_INVALID, 
				"Đơn hàng đã được thanh toán, không thể tạo mã nộp tiền."
		);
		channelAccount = userService.findByUserName(order.getChannel().toUpperCase()).orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy thông tin merchant"));
		templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(Method.QRCODE_VA.name(), order.getAmount(), order.getChannel());
		requestId = emoneyPrefixQrcode + Utils.generateTransactionCode(10);
		// NOTE : Tạm bỏ discount khi dùng VA
		discountAmount = 0l;
		order.setDiscount(null);
		issuerId = Optional.ofNullable(qrCodeIssuerRouter.getIssuerId(order)).filter(StringUtils::hasText).orElse(request.getBankCode());
		calculatePaymentFee = paymentFeeFacade.calculateFee(order.getAmount(), discountAmount, Method.QRCODE_VA, order.getChannel());
		
		Date date = new Date();
		Transaction parentTransaction = createParentTransaction(order, calculatePaymentFee, providerAccount, date);
		parentTransaction.setBankCode(issuerId);
		Transaction merchantFeeTransaction = createMerchantFeeTransaction(order, parentTransaction, calculatePaymentFee, channelAccount, date);
		Payment payment = createPayment(order, parentTransaction, calculatePaymentFee, date);
		payment.setAuthorizationId(requestId);
		payment.setPayerPhone(request.getPhone());
		QRCodeResource qrCodeResource = initQrCodeResource(order, payment, request, requestId, date);
		// @formatter:on

		// @formatter:off - Persist Payment & Transaction
		try {
			commandExecutorService.transactional().execute(
					paymentCommander.doPersist(parentTransaction),
					Commands.withName("Set id payment & merchant fee").command(() -> {
						payment.setId(parentTransaction.getId());
						qrCodeResource.setPaymentId(parentTransaction.getId());
						if(merchantFeeTransaction != null) {
							merchantFeeTransaction.setParentId(parentTransaction.getId());
						}
						return null;
					}),
					paymentCommander.doPersist(payment),
					merchantFeeTransaction != null ? paymentCommander.doPersist(merchantFeeTransaction) : Commands.skip("Persist Merchant Fee Transaction"),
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
			commandExecutorService.transactional().execute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.VA_CREATE_FAILED),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.FAILED),
					doPersistQRCodeResource(qrCodeResource)
			);
			throw new RestException(PaymentCode.VA_CREATE_FAILED, "Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
		}
		// @formatter:on

		// @formatter:off - Khởi tạo VA_QRCode thành công
		qrCodeResource.setAccountNumber(responseEMoney.getResources().get(0).getAccountNumber());
		commandExecutorService.transactional().execute(
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.VA_QRCODE_CREATED_SUCCESS),
				doPersistQRCodeResource(qrCodeResource)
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
		return Commands.withName("Persist QrCodeResource").command(() -> {
			qrCodeResourceService.save(qrCodeResource);
			return null;
		});
	}

	protected QRCodeResource initQrCodeResource(Order order, Payment payment, QRCodeRequest request, String requestId,
			Date date) throws Exception {
		
		String name = "PAYTECH " + order.getChannel().toUpperCase();
		if (order.getChannel().toUpperCase().equals("MEDON")) {
			name = "PAYTECH MEDLATEC";
		}
		
		QRCodeResource qrCodeResource = new QRCodeResource();
		qrCodeResource.setOrderId(order.getId());
		qrCodeResource.setAmount(payment.getAmount());
		qrCodeResource.setResourceId(emoneyPrefixQrcode + Utils.generateTransactionCode(10));
		qrCodeResource.setRequestId(requestId);
		qrCodeResource.setIssuerId(payment.getBankCode().toUpperCase());
		qrCodeResource.setMemo(order.getMemo());
		qrCodeResource.setIdNo(request.getIdNo());
		qrCodeResource.setFullname(name);
		qrCodeResource.setEmail(request.getEmail());
		qrCodeResource.setPhoneNumber(request.getPhone());
		qrCodeResource.setCreatedTime(date);
		qrCodeResource.setUpdatedTime(date);
		return qrCodeResource;
	}
	
}
