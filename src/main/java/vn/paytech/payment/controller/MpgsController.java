package vn.paytech.payment.controller;

import java.util.Optional;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.URI;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.mpgs.MpgsAuthenticationScheme;
import vn.paytech.payment.io.mpgs.SessionCreateResponseDto;
import vn.paytech.payment.io.payment.AuthorizeVO;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.service.facade.payment.mpgs.MpgsPaymentManager;
import vn.paytech.payment.service.facade.payment.mpgs.execute.io.MpgsIpnResult;
import vn.paytech.payment.utils.Utils;

@CrossOrigin
@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V1 + URI.MPGS)
public class MpgsController extends BaseController {

	@Autowired
	private MpgsPaymentManager mpgsPaymentManager;

	// @formatter:off
	@GetMapping(value = "/session/create/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<SessionCreateResponseDto> sessionCreate(
			@PathVariable(name = "id") String id,
			@RequestHeader(name = "orderKey") String orderKey) throws Exception {
		return ResponseEntity.ok(mpgsPaymentManager.sessionCreate(id, orderKey));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/payment/authorize", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<?> create(
			@RequestBody PaymentAuthorizeRequest request,
			@RequestHeader(name = "orderKey", required = false) String orderKey,
			HttpServletRequest http) throws Exception {
		super.validateRequest(request);
		log.info("[MPGS Authorize] Request : {}", mapper.writeValueAsString(request));
		String ipAddress = http.getHeader("X-FORWARDED-FOR");
		if (Utils.isEmpty(ipAddress)) {
			ipAddress = http.getRemoteAddr();
			if (Utils.isEmpty(ipAddress)) {
				ipAddress = "0.0.0.0";
			}
		}
		request.setOrderKey(Optional.ofNullable(orderKey).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR)));
		request.setIpAddress(ipAddress);
		AuthorizeVO responseDto = mpgsPaymentManager.authorize(request);
		return response(responseDto);
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/payment/approve", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<?> approvePayment(HttpServletRequest http) throws Exception {
		String orderId = http.getParameter("order.id");
		String transactionId = http.getParameter("transaction.id");
		String result = http.getParameter("result");
		String gatewayRecommendation = http.getParameter("response.gatewayRecommendation");
		String signature = http.getParameter("signature");
		String cardSecurityCode = http.getParameter("csc");
		MpgsAuthenticationScheme scheme = MpgsAuthenticationScheme.valueOf(http.getParameter("scheme"));

		return ResponseEntity.status(HttpStatus.FOUND)
				.location(new java.net.URI(mpgsPaymentManager.approve(
						MpgsIpnResult.builder()
						.orderId(orderId)
						.transactionId(transactionId)
						.result(result)
						.gatewayRecommendation(gatewayRecommendation)
						.signature(signature)
						.cardSecurityCode(cardSecurityCode)
						.authenticationScheme(scheme)
						.build())
					)
				)
				.build();
	}
	// @formatter:on

	@CrossOrigin(origins = "*")
	@GetMapping(value = "/html-form/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<?> getHtmlNapas(@PathVariable(name = "id") String id) throws Exception {
		return response(mpgsPaymentManager.getHtmlForm(id));
	}

}
