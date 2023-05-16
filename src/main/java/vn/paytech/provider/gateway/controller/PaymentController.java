package vn.paytech.provider.gateway.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.client.EMoneyServiceClient;
import vn.paytech.provider.gateway.client.TransactionServiceClient;
import vn.paytech.provider.gateway.common.URI;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.io.Bank;
import vn.paytech.provider.gateway.io.QRCodeRequest;
import vn.paytech.provider.gateway.io.TransactionCreateResponse;
import vn.paytech.provider.gateway.io.QRCodeEMoneyResponse;

@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V1)
@Slf4j
public class PaymentController extends BaseController {
	
	private final EMoneyServiceClient emoneyServiceClient;
	private final TransactionServiceClient transactionServiceClient;
	
	public PaymentController(EMoneyServiceClient emoneyServiceClient, TransactionServiceClient transactionServiceClient) {
		this.emoneyServiceClient = emoneyServiceClient;
		this.transactionServiceClient = transactionServiceClient;
	}
	
	@CrossOrigin(origins = "*")
	@GetMapping(value = "/test", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity test(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "saveOrder", required = false, defaultValue = "true") boolean saveOrder
			) throws RestException, Exception {
		requestBody = "test";
		return response("test");
	}
	
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/get-bank-transfer-method", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity bankTransferMethod(
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "saveOrder", required = false, defaultValue = "false") boolean saveOrder
			) throws RestException, Exception {
		Map<String, Object> fields1 = new HashMap<>();
		fields1.put("email", "Email nhận");
		fields1.put("expire_time", "Hạn nạp tiền");
		
		Bank bank1 = new Bank("/image/icon/tcb.png", "tcb", true, fields1);
		Bank bank2 = new Bank("/image/icon/msb.png", "msb", false, fields1);
		List<Bank> listBank = new ArrayList<>();
		listBank.add(bank1);
		listBank.add(bank2);
		return response(listBank);
	}
	
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/request-qrcode-va", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity qrCodeRequest(
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "saveOrder", required = false, defaultValue = "false") boolean saveOrder,
			@RequestBody QRCodeRequest request
			) throws RestException, Exception {
		requestBody = mapper.writeValueAsString(request);
		
		/**
		 * Validate lại order: to-do
		 */
		
		/** 
		 * gọi sang transaction service khởi tạo giao dịch
		 * khởi tạo thành công	-> update payment status -> TXN_CREATED_SUCCESS
		 * khởi tạo thất bại	-> update payment status -> TXN_CREATED_FAILED
		 */
		Long fromUserId = 1L;
		Long toUserId = 1L;
		Long amount = 10000L;
		Long fee = 0L;
		TransactionCreateResponse transactionCreateResponse = transactionServiceClient.create(request, fromUserId, toUserId, amount, fee);
		
		log.info("transactionCreateResponse: {}", mapper.writeValueAsString(transactionCreateResponse));
		
		/** 
		 * khởi tạo payment db với method VA
		 * insert payment có status = CREATED
		 */
//		Payment payment = paymentService.create(request);
		
		/** 
		 * chuẩn bị gọi sang transaction service khởi tạo giao dịch
		 * cập nhật payment status -> TXN_CREATE_PENDING
		 */
		
		
		
		/**
		 * 
		 */
		
		
		
		QRCodeEMoneyResponse response = emoneyServiceClient.requestQRCodeVA();
		
		return response(response);
	}
}
