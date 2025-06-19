package vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb;

import java.util.Date;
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

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.service.PaymentService;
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
	protected final ObjectMapper mapper;
	protected final Validator validator;

	@Value("${wallet.deposit.vcb.secretKey}")
	protected String secretKey;

	@SneakyThrows
	@Override
	public VcbIpnRequest apply(VcbIpnRequest request) {
		// @formatter:off
		logger.info("[VCB] IPN Request : {}", mapper.writeValueAsString(request));
		
		Payment payment;
		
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
		
		logger.info("[VCB] Receiving IPN with Payment[{}]", payment.getId());
		
		try {
			payment.setResponseCode(request.getPayload().getResponseCode());
			payment.setResponseMessage(request.getPayload().getResponseDesc());
			payment.setResponseDate(new Date());
		} catch (Exception e) {
			logger.warn("Có lỗi xảy ra khi persist payment.");
			logger.error(e.getMessage(), e);
		}
		
		switch (request.getPayload().getState()) {
		case "approved":
			walletDepositService.deposit(payment);
			break;
		case "failed":
		case "authen_failed":
		case "expired":
			walletDepositService.reject(payment);
			break;
		}
		
		request.getPayload().setResponseCode("00");
		request.getPayload().setResponseDesc("Success");
		request.getPayload().setState("approved");
		return request;
		// @formatter:on
	}

	protected boolean verify(VcbIpnRequest request) {
		// @formatter:off
		try {
			String rawData = String.join("|", 
				request.getHeader().getRequestId(),
				request.getHeader().getRequestTime(),
				request.getPayload().getId(),
				request.getPayload().getResponseCode(),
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
