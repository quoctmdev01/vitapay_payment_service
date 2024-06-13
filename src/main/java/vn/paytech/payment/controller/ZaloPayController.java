package vn.paytech.payment.controller;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import vn.paytech.payment.common.URI;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.service.facade.payment.zalopay.ZaloPayPaymentManager;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayIpnRequest;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayResultData;
import vn.paytech.payment.utils.Utils;

@CrossOrigin
@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V1 + URI.ZALO_PAY)
public class ZaloPayController extends BaseController {

	@Autowired
	private ZaloPayPaymentManager zaloPayPaymentManager;

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/payment/authorize", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<?> create(
			@RequestBody PaymentAuthorizeRequest request,
			@RequestHeader(name = "orderKey") String orderKey, 
			HttpServletRequest http) throws Exception {
		super.validateRequest(request);
		String ipAddress = http.getHeader("X-FORWARDED-FOR");
		if (Utils.isEmpty(ipAddress)) {
			ipAddress = http.getRemoteAddr();
			if (Utils.isEmpty(ipAddress)) {
				ipAddress = "0.0.0.0";
			}
		}
		request.setOrderKey(orderKey);
		request.setIpAddress(ipAddress);
		return response(zaloPayPaymentManager.authorize(request));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@GetMapping(value = "/payment/{id}")
	@ResponseBody
	public ResponseEntity<?> result(
			@PathVariable String id,
			@RequestParam(required = false) int appid,
			@RequestParam(required = false) String apptransid,
			@RequestParam(required = false) String bankcode,
			@RequestParam(required = false) Integer pmcid,
			@RequestParam(required = false) Long amount,
			@RequestParam(required = false) Long discountamount,
			@RequestParam(required = false) Integer status,
			@RequestParam(required = false) String checksum) throws Exception {
		return ResponseEntity.status(HttpStatus.FOUND)
				.location(new java.net.URI(
						zaloPayPaymentManager.result(
								ZaloPayResultData.builder()
									.id(id)
									.appid(appid)
									.apptransid(apptransid)
									.bankcode(bankcode)
									.pmcid(pmcid)
									.amount(amount)
									.discountamount(discountamount)
									.status(status)
									.checksum(checksum)
									.build()
						)
					)
				)
				.build();
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/payment/{id}")
	@ResponseBody
	public ResponseEntity<?> callback(@PathVariable String id, @RequestBody ZaloPayIpnRequest data) throws Exception {
		return ResponseEntity.ok(zaloPayPaymentManager.approve(id, data));
	}
	// @formatter:on

}
