package vn.paytech.payment.service.facade.payment.mpgs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.io.mpgs.SessionCreateResponseDto;
import vn.paytech.payment.io.payment.PaymentAuthorizeResponse;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.outbox.mpgs.MpgsPaymentOutboxData;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.service.facade.payment.mpgs.authorize.MpgsPaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.mpgs.connect.MpgsConnect;
import vn.paytech.payment.service.facade.payment.mpgs.execute.MpgsPaymentExecutor;
import vn.paytech.payment.service.facade.payment.mpgs.execute.io.MpgsIpnResult;

@Service
@RequiredArgsConstructor
public class MpgsPaymentManager {

	private static final Logger logger = LoggerFactory.getLogger(MpgsPaymentManager.class);

	private final OrderService orderService;
	private final PaymentFeeFacade paymentFeeFacade;

	private final MpgsPaymentAuthorizer mpgsPaymentAuthorizer;
	private final MpgsPaymentExecutor mpgsPaymentExecutor;

	private final MpgsConnect mpgsConnect;
	private final RedisTemplate<String, String> redisTemplate;
	private final OrderRequestAuthenticatorService orderRequestAuthenticatorService;

	// ----------------------------- SESSION CREATE -----------------------------
	/**
	 * Tạo session Mpgs
	 */
	public SessionCreateResponseDto sessionCreate(String orderId, String orderKey) {
		// @formatter:off
		Order order = null;
		CalculateFeeData calculatePaymentFee = null;
		SessionCreateResponseDto sessionCreateResponse = null;
		order = orderService.findById(orderId);
		orderRequestAuthenticatorService.validateRequest(order, orderKey);
		calculatePaymentFee = paymentFeeFacade.calculateFee(order.getAmount(), 0l, Method.INTERNATIONAL_CARD.name(), order.getChannel());
		sessionCreateResponse = mpgsConnect.createSession();
		sessionCreateResponse.setFee(calculatePaymentFee.getUserFee());
		// @formatter:on
		return sessionCreateResponse;
	}

	public PaymentAuthorizeResponse authorize(PaymentAuthorizeRequest authorizeRequest) throws Exception {
		logger.info("[MPGS] Authorize Request : {}", authorizeRequest);
		return mpgsPaymentAuthorizer.authorize(authorizeRequest);
	}

	public String approve(MpgsIpnResult ipnResult) throws Exception {
		logger.info("[MPGS] Approve Request : {}", ipnResult);
		return mpgsPaymentExecutor.approve(ipnResult);
	}

	public void inquiry(MpgsPaymentOutboxData outboxData) throws Exception {
		logger.info("[MPGS] Inquiry Request : {}", outboxData);
		mpgsPaymentExecutor.inquiry(outboxData);
	}

	// ----------------------------- GET HTML FORM -----------------------------
	/**
	 * Lấy form html lưu trên redis
	 */
	public String getHtmlForm(String id) {
		return redisTemplate.opsForValue().get(id);
	}

}
