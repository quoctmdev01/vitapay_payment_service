package vn.paytech.payment.controller.v2;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.URI;
import vn.paytech.payment.common.ValidationConstants.QrCodeVaRefundRequestValidation;
import vn.paytech.payment.controller.BaseController;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.emoney.QRCodeRequest;
import vn.paytech.payment.io.emoney.QRCodeVAIPNRequest;
import vn.paytech.payment.io.vitapay.ConfirmRefundTransactionRequest;
import vn.paytech.payment.io.vitapay.ExecuteRefundTransactionRequest;
import vn.paytech.payment.service.facade.payment.qr.QrCodePaymentFacade;
import vn.paytech.payment.service.facade.refund.executor.QrCodeRefundExecutor;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;

@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V2)
@Slf4j
public class PaymentControllerV2 extends BaseController {

	@Autowired
	private QrCodePaymentFacade qrCodePaymentFacade;

	@Autowired
	private QrCodeRefundExecutor transactionRefundFacade;

	@CrossOrigin(origins = "*")
	@PostMapping(value = "/qrcode-va-ipn", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public ResponseEntity<?> qrCodeVaIPN(@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(value = "requestId", required = true) String requestId,
			@RequestHeader(value = "accountId", required = true) String accountId,
			@RequestHeader(value = "partnerId", required = true) String partnerId,
			@RequestHeader(value = "requestTime", required = true) String requestTime,
			@RequestParam(value = "mappingId", required = true) String mappingId,
			@RequestParam(value = "accountNumber", required = true) String accountNumber,
			@RequestParam(value = "accountName", required = true) String accountName,
			@RequestParam(value = "issuerId", required = true) String issuerId,
			@RequestParam(value = "issuerName", required = true) String issuerName,
			@RequestParam(value = "type", required = true) String type,
			@RequestParam(value = "amount", required = true) Long amount,
			@RequestParam(value = "transactionId", required = true) String transactionId,
			@RequestParam(value = "resourceId", required = true) String resourceId,
			@RequestParam(value = "refer", required = false) String refer,
			@RequestParam(value = "status", required = true) String status,
			@RequestParam(value = "receiveTime", required = true) String receiveTime,
			@RequestParam(value = "checksum", required = true) String checksum) throws RestException, Exception {

		QRCodeVAIPNRequest request = new QRCodeVAIPNRequest(channel, requestId, accountId, partnerId, requestTime,
				mappingId, accountNumber, accountName, issuerId, issuerName, type, amount, transactionId, resourceId,
				refer, status, receiveTime, checksum);

		log.info("[QRCODE VA] Request Ipn : {}", mapper.writeValueAsString(request));
		requestBody = mapper.writeValueAsString(request);
		return ResponseEntity.ok(qrCodePaymentFacade.qrCodeVaIPN(request));
	}

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/request-qrcode-va", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<?> qrCodeRequest(
			@RequestHeader(name = "channel", required = true) String channel,
			@Valid @RequestBody QRCodeRequest request) throws RestException, Exception {
		requestBody = mapper.writeValueAsString(request);
		return response(qrCodePaymentFacade.qrCodeRequest(channel, request));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/refund-transaction", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> requestRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestBody RefundRequest createRequest) throws Exception {
		log.info("Refund transaction request : {}", mapper.writeValueAsString(createRequest));
		return response(CommonCode.OK, transactionRefundFacade.requestRefundTransaction(createRequest));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/refund-transaction/confirm")
	public ResponseEntity<?> confirmRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestBody @Validated ConfirmRefundTransactionRequest executeRequest) throws Exception {
		log.info("[REFUND TRANSACTION] Confirm Request : {}", mapper.writeValueAsString(executeRequest));
		transactionRefundFacade.confirmRefundTransaction(executeRequest);
		return response(CommonCode.OK);
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/refund-transaction/reject")
	public ResponseEntity<?> rejectRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestBody @Validated ConfirmRefundTransactionRequest confirmRequest) throws Exception {
		log.info("[REFUND TRANSACTION] Reject Request : {}", mapper.writeValueAsString(confirmRequest));
		transactionRefundFacade.rejectRefundTransaction(confirmRequest);
		return response(CommonCode.OK);
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/refund-transaction/execute")
	public ResponseEntity<?> executeRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestBody @Validated(QrCodeVaRefundRequestValidation.class) ExecuteRefundTransactionRequest executeRequest) throws Exception {
		log.info("Execute refund transaction request : {}", mapper.writeValueAsString(executeRequest));
		transactionRefundFacade.approveRefundTransaction(executeRequest);
		return response(CommonCode.OK);
	}
	// @formatter:on

}
