package vn.paytech.payment.controller.v2;

import javax.validation.Valid;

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

import lombok.extern.slf4j.Slf4j;
import vn.paytech.payment.client.EMoneyServiceClient;
import vn.paytech.payment.client.OrderServiceClient;
import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.client.TransactionServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.URI;
import vn.paytech.payment.controller.BaseController;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.emoney.QRCodeRequest;
import vn.paytech.payment.io.emoney.QRCodeVAIPNRequest;
import vn.paytech.payment.io.vitapay.ConfirmRefundTransactionRequest;
import vn.paytech.payment.io.vitapay.CreateRefundTransactionRequest;
import vn.paytech.payment.io.vitapay.ExecuteRefundTransactionRequest;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.facade.PaymentFacade;
import vn.paytech.payment.service.facade.TransactionRefundFacade;

@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V2)
@Slf4j
public class PaymentControllerV2 extends BaseController {

	private final PaymentFacade paymentFacade;
	private final TransactionRefundFacade transactionRefundFacade;
	private final UserService userService;
	private final EMoneyServiceClient emoneyServiceClient;
	private final OrderServiceClient orderServiceClient;
	private final PaymentServiceClient paymentServiceClient;
	private final TransactionServiceClient transactionServiceClient;

	// @formatter:off
	public PaymentControllerV2(
			PaymentFacade paymentFacade, 
			TransactionRefundFacade transactionRefundFacade,
			UserService userService, 
			EMoneyServiceClient emoneyServiceClient,
			OrderServiceClient orderServiceClient, 
			PaymentServiceClient paymentServiceClient,
			TransactionServiceClient transactionServiceClient) {
		this.paymentFacade = paymentFacade;
		this.transactionRefundFacade = transactionRefundFacade;
		this.userService = userService;
		this.emoneyServiceClient = emoneyServiceClient;
		this.orderServiceClient = orderServiceClient;
		this.paymentServiceClient = paymentServiceClient;
		this.transactionServiceClient = transactionServiceClient;
	}
	// @formatter:on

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
			@RequestParam(value = "receiveTime", required = true) String receiveTime,
			@RequestParam(value = "checksum", required = true) String checksum) throws RestException, Exception {

		QRCodeVAIPNRequest request = new QRCodeVAIPNRequest(mappingId, accountNumber, accountName, issuerId, issuerName,
				type, amount, transactionId, resourceId, refer, receiveTime);

		log.info("request ipn: " + mapper.writeValueAsString(request));

		requestBody = mapper.writeValueAsString(request);

		Order order = paymentFacade.qrCodeVaIPN(channel, requestId, accountId, partnerId, requestTime, mappingId,
				accountNumber, accountName, issuerId, issuerName, type, amount, transactionId, resourceId, refer,
				receiveTime, checksum);

		return response(order);
	}

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/request-qrcode-va", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<?> qrCodeRequest(
			@RequestHeader(name = "channel", required = true) String channel,
			@Valid @RequestBody QRCodeRequest request) throws RestException, Exception {
		requestBody = mapper.writeValueAsString(request);
		return response(paymentFacade.qrCodeRequest(channel, request));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/refund-transaction", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> requestRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestBody CreateRefundTransactionRequest createRequest) throws Exception {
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
			@RequestBody ConfirmRefundTransactionRequest executeRequest) throws Exception {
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
			@RequestBody ConfirmRefundTransactionRequest confirmRequest) throws Exception {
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
			@RequestBody @Valid ExecuteRefundTransactionRequest executeRequest) throws Exception {
		log.info("Execute refund transaction request : {}", mapper.writeValueAsString(executeRequest));
		transactionRefundFacade.executeRefundTransaction(executeRequest);
		return response(CommonCode.OK);
	}
	
}
