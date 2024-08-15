package vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb;

import java.text.DecimalFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.validation.ConstraintViolation;
import javax.validation.Validator;

import org.apache.commons.codec.binary.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import vn.paytech.payment.client.NotificationServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.entity.Bank;
import vn.paytech.payment.entity.BankMessage;
import vn.paytech.payment.entity.DeviceInfo;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.io.notification.NotificationRequest;
import vn.paytech.payment.io.notification.NotifyContent;
import vn.paytech.payment.service.BankMessageService;
import vn.paytech.payment.service.BankService;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.DeviceInfoService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.facade.wallet.deposit.adapter.WalletDepositAdapter;
import vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb.io.VcbIpnRequest;
import vn.paytech.payment.service.facade.wallet.deposit.service.WalletDepositService;
import vn.paytech.payment.utils.AssertUtil;

@Component
@RequiredArgsConstructor
public class VietcombankDepositAdapter implements WalletDepositAdapter<VcbIpnRequest, VcbIpnRequest> {

	private static final Logger logger = LoggerFactory.getLogger(VietcombankDepositAdapter.class);

	protected final WalletDepositService walletDepositService;
	protected final PaymentService paymentService;
	protected final UserService userService;
	protected final DeviceInfoService deviceInfoService;
	protected final BankService bankService;
	protected final BankMessageService bankMessageService;
	protected final CommandExecutorService commandExecutorService;
	protected final PaymentCommander paymentCommander;
	protected final NotificationServiceClient notificationServiceClient;
	protected final ObjectMapper mapper;
	protected final Validator validator;

	@Value("${wallet.deposit.vcb.secretKey}")
	protected String secretKey;

	@Override
	public VcbIpnRequest apply(VcbIpnRequest request) {
		// @formatter:off
		logger.info("[VCB] IPN Request : {}", request);
		
		Payment payment;
		Bank bank;
		DeviceInfo deviceInfo;
		String subject; 
		String content; 
		
		Optional.ofNullable(request)
			.map(validator::validate)
			.filter(s -> !s.isEmpty())
			.ifPresent(errors -> { 
				String msg = errors.stream().map(ConstraintViolation<VcbIpnRequest>::getMessage).collect(Collectors.joining(", "));
				logger.error("Có lỗi xảy ra khi validate VCB Ipn Request : {}", msg);
				throw new FailureResultRestException(CommonCode.REQUEST_INVALID, msg);
			});
		
		AssertUtil.isTrue(verify(request), CommonCode.SIGN_INVALID);
		
		payment = paymentService.findPayment(null, null, request.getPayload().getMerchantTxnRef(), TransactionType.DEPOSIT, "vcb", null)
			.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy payment."));
		bank = bankService.findBank(payment.getBankCode())
			.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy Bank với bankCode : " + payment.getBankCode()));
		deviceInfo = userService.findById(Long.valueOf(payment.getPayerId()))
			.map(User::getDeviceId)
			.filter(StringUtils::hasText)
			.flatMap(deviceInfoService::findDevice)
			.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy DeviceInfo"));
		
		switch (request.getPayload().getState()) {
		case "approved":
			walletDepositService.deposit(payment);
			subject = "Nạp tiền thành công";
			content = String.format("Bạn vừa nạp tiền thành công %s đ từ ngân hàng %s.", thousandSeparator(payment.getAmount()), bank.getName());
			break;
		case "failed":
		case "authen_failed":
		case "expired":
			walletDepositService.reject(payment);
			subject = "Nạp tiền thất bại";
			content = bankMessageService.findBank(payment.getBankCode(), request.getPayload().getResponseCode(), null).map(BankMessage::getPaytechMessage).orElse("Có lỗi xảy ra, hãy thử lại sau.");
			break;
		default:
			subject = "Giao dịch đang chờ xử lý";
			content = "Giao dịch đang chờ xử lý, vui lòng thử lại sau.";
		}
		
		try {
			payment.setResponseCode(request.getPayload().getResponseCode());
			payment.setResponseMessage(request.getPayload().getResponseDesc());
			payment.setResponseDate(new Date());
			commandExecutorService.transactionalExecute(paymentCommander.doPersistPayment(payment));
		} catch (Exception e) {
			logger.warn("Có lỗi xảy ra khi persist payment.");
			logger.error(e.getMessage(), e);
		}
		
		request.getPayload().setResponseCode("00");
		request.getPayload().setResponseDesc("Success");
		request.getPayload().setState("approved");
		
		commandExecutorService.asyncExecute(Command.withName("Notify User")
			.command(() -> { 
				pushNotification(payment, deviceInfo, subject, content);
				return null;
			})
		);
		
		return request;
		// @formatter:on
	}

	// ---

	@SneakyThrows
	protected void pushNotification(Payment payment, DeviceInfo deviceInfo, String subject, String content) {
		// @formatter:off
		Map<String, String> data = new HashMap<>();
		data.put("notification", mapper.writeValueAsString(NotifyContent.builder().type("transaction_detail").id(payment.getId()).build()));
		NotificationRequest request = NotificationRequest.builder()
			.token(deviceInfo.getTokenCode())
			.subject(subject)
			.content(content)
			.data(data)
			.build();
		notificationServiceClient.pushNotify(request);
		// @formatter:on
	}

	protected String thousandSeparator(long number) {
		DecimalFormat df = new DecimalFormat("###,###,###");
		return df.format(number);
	}

	// ---

	protected boolean verify(VcbIpnRequest request) {
		// @formatter:off
		try {
			String rawData = String.join("|", 
				request.getHeader().getRequestId(),
				request.getHeader().getRequestTime(),
				request.getPayload().getId(),
				request.getPayload().getMobile(),
				request.getPayload().getTransId(),
				request.getPayload().getUserId(),
				request.getPayload().getMerchantTxnRef(),
				request.getPayload().getState()
			);
			return request.getSignature().equals(hmacSha256Base64(secretKey, rawData));
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		return false;
		// @formatter:on
	}

	protected String hmacSha256Base64(String key, String data) throws Exception {
		return Base64.encodeBase64URLSafeString(hmacSha256(key.getBytes("UTF-8"), data));
	}

	protected byte[] hmacSha256(byte[] key, String data) throws Exception {
		SecretKeySpec signingKey = new SecretKeySpec(key, "HMACSHA256");
		Mac mac = Mac.getInstance("HMACSHA256");
		mac.init(signingKey);
		return mac.doFinal(data.getBytes("UTF-8"));
	}

}
