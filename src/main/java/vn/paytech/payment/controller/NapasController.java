package vn.paytech.payment.controller;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import javax.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriUtils;

import vn.paytech.payment.common.URI;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.napas.NapasIpnRequest;
import vn.paytech.payment.io.napas.NapasIpnResult;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.service.facade.payment.napas.NapasPaymentManager;

@RestController
@RequestMapping(value = URI.PAYMENT_SERVICE + URI.API + URI.V1 + "/napas")
public class NapasController extends BaseController {

	private static final Logger logger = LoggerFactory.getLogger(NapasController.class);

	@Autowired
	private NapasPaymentManager napasPaymentManager;

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/authorize", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<?> authorize(
			@RequestHeader(name = "orderKey", required = false) String orderKey, 
			@RequestBody PaymentAuthorizeRequest request,
			HttpServletRequest httpRequest) throws Exception {
		super.validateRequest(request);
		logger.info("[NAPAS] Authorize Request : Order[{}]", request.getOrderId());
		request.setIpAddress(httpRequest.getRemoteAddr());
		request.setOrderKey(Optional.ofNullable(orderKey).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR)));
		return response(napasPaymentManager.authorize(request));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/approve", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public ResponseEntity<?> approve(
			@RequestParam(name = "paymentId") String paymentId,
			@RequestParam(name = "correlationId") String correlationId,
			@RequestParam(name = "channel") String channel,
			@RequestParam(name = "authenticationScheme") String authenticationScheme,
			@RequestParam(name = "signature") String signature,
			@RequestParam(name = "napasResult") String napasResult) throws Exception {
		logger.info("[NAPAS] Approve Payment Request : Payment[{}], AuthenticationScheme[{}], Data : {}", paymentId, authenticationScheme, napasResult);
		return ResponseEntity.status(HttpStatus.FOUND)
				.location(new java.net.URI(
						napasPaymentManager.approve(new NapasIpnRequest(paymentId, correlationId, channel, authenticationScheme, UriUtils.decode(signature, StandardCharsets.UTF_8), mapper.readValue(napasResult, NapasIpnResult.class))
						)))
				.build();
	}
	// @formatter:on

}
