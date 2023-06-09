package vn.paytech.provider.gateway.controller;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.validation.Valid;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpMethod;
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
import vn.paytech.provider.gateway.client.EMoneyServiceClient;
import vn.paytech.provider.gateway.client.OrderServiceClient;
import vn.paytech.provider.gateway.client.PaymentServiceClient;
import vn.paytech.provider.gateway.client.TransactionServiceClient;
import vn.paytech.provider.gateway.client.VitapayWalletApiServiceClient;
import vn.paytech.provider.gateway.common.JCode;
import vn.paytech.provider.gateway.common.JCode.CommonCode;
import vn.paytech.provider.gateway.common.JCode.OrderCode;
import vn.paytech.provider.gateway.common.JCode.PaymentCode;
import vn.paytech.provider.gateway.common.JCode.ProviderCode;
import vn.paytech.provider.gateway.common.JCode.TransactionCode;
import vn.paytech.provider.gateway.common.JCode.WalletCode;
import vn.paytech.provider.gateway.common.URI;
import vn.paytech.provider.gateway.entity.Invoice;
import vn.paytech.provider.gateway.entity.Order;
import vn.paytech.provider.gateway.entity.Payment;
import vn.paytech.provider.gateway.entity.ProductCost;
import vn.paytech.provider.gateway.entity.TemplateSetting;
import vn.paytech.provider.gateway.entity.Transaction;
import vn.paytech.provider.gateway.entity.User;

import org.springframework.validation.BindingResult;
import vn.paytech.provider.gateway.common.JConstants.EMoneyConst;
import vn.paytech.provider.gateway.common.JConstants.FeeType;
import vn.paytech.provider.gateway.common.JConstants.FormatType;
import vn.paytech.provider.gateway.common.JConstants.InvoiceStatus;
import vn.paytech.provider.gateway.common.JConstants.Method;
import vn.paytech.provider.gateway.common.JConstants.OrderStatus;
import vn.paytech.provider.gateway.common.JConstants.PaymentStatus;
import vn.paytech.provider.gateway.common.JConstants.TransactionStatus;
import vn.paytech.provider.gateway.common.JConstants.TransactionType;
import vn.paytech.provider.gateway.common.JConstants.TransferType;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.exception.SaveDataException;
import vn.paytech.provider.gateway.io.Bank;
import vn.paytech.provider.gateway.io.GetBankTransfer;
import vn.paytech.provider.gateway.io.OrderResponse;
import vn.paytech.provider.gateway.io.TemplateSettingVO;
import vn.paytech.provider.gateway.io.TransactionCreateResponse;
import vn.paytech.provider.gateway.io.emoney.QRCodeEMoneyResponse;
import vn.paytech.provider.gateway.io.emoney.QRCodeRequest;
import vn.paytech.provider.gateway.io.emoney.QRCodeVAIPNRequest;
import vn.paytech.provider.gateway.io.vitapay.ApprovePaymentResponse;
import vn.paytech.provider.gateway.service.TemplateMerchantMappingService;
import vn.paytech.provider.gateway.service.TemplateService;
import vn.paytech.provider.gateway.service.TemplateSettingService;
import vn.paytech.provider.gateway.service.UserService;
import vn.paytech.provider.gateway.utils.Utils;

@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V1)
@Slf4j
public class PaymentController extends BaseController {
	
	private final EMoneyServiceClient emoneyServiceClient;
	private final TransactionServiceClient transactionServiceClient;
	private final OrderServiceClient orderServiceClient;
	private final VitapayWalletApiServiceClient vitapayServiceClient;
	private final PaymentServiceClient paymentServiceClient;
	
	private final TemplateService templateService;
	private final TemplateSettingService templateSettingService;
	private final TemplateMerchantMappingService templateMerchantMappingService;
	private final UserService userService;
	
	public PaymentController(EMoneyServiceClient emoneyServiceClient, TransactionServiceClient transactionServiceClient, OrderServiceClient orderServiceClient, VitapayWalletApiServiceClient vitapayServiceClient, PaymentServiceClient paymentServiceClient, TemplateService templateService, TemplateSettingService templateSettingService, TemplateMerchantMappingService templateMerchantMappingService, UserService userService) {
		this.templateService = templateService;
		this.templateSettingService = templateSettingService;
		this.templateMerchantMappingService =templateMerchantMappingService;
		this.emoneyServiceClient = emoneyServiceClient;
		this.transactionServiceClient = transactionServiceClient;
		this.orderServiceClient = orderServiceClient;
		this.vitapayServiceClient = vitapayServiceClient;
		this.paymentServiceClient = paymentServiceClient;
		this.userService = userService;
	}
	
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/test", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public ResponseEntity test(
			@RequestHeader("requestId") String requestId,
            @RequestHeader("accountId") String accountId,
            @RequestHeader("partnerId") String partnerId,
            @RequestHeader("requestTime") String requestTime,
            @RequestParam("mappingId") String mappingId,
            @RequestParam("accountNumber") String accountNumber,
            @RequestParam("accountName") String accountName,
            @RequestParam("issuerId") String issuerId,
            @RequestParam("issuerName") String issuerName,
            @RequestParam("type") String type,
            @RequestParam("amount") Long amount,
            @RequestParam("transactionId") String transactionId,
            @RequestParam("receiveTime") String receiveTime,
            @RequestParam("checksum") String checksum
			) throws RestException, Exception {
		requestBody = "test";
		log.info("requestId: {}, accountId: {}, partnerId: {}, requestTime: {}", requestId, accountId, partnerId, requestTime);
		log.info("mappingId: {}, accountNumber: {}, accountName: {}, issuerId: {}, issuerName: {}, type: {}, amount: {}, transactionId: {}, receiveTime: {}, checksum: {}", mappingId, accountNumber, accountName, issuerId, issuerName, type, amount, transactionId, receiveTime, checksum);
		
		// validate requestId, mappingId, transactionId
		restTemplate.exchange("https://872618a92c990b02d7e90ea24438fff4.m.pipedream.net", HttpMethod.POST, null, Object.class);

		return response("test");
	}
	
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/get-bank-transfer-method", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity bankTransferMethod(
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestBody GetBankTransfer request
			) throws RestException, Exception {
		String payChannel = request.getChannel();
		String method = Method.QRCODE_VA.name();
		
		Optional<Order> _order = orderService.findById(request.getOrderId());
		if(!_order.isPresent()) {
			throw new RestException(OrderCode.ORDER_NOT_FOUND);
		}
		Order order = _order.get();
		
		// tạm remove discount
		order.setDiscount(null);
		orderService.save(order);
		
		Long fee = 0L;
		
		TemplateSettingVO templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(method, order.getAmount(), payChannel);
		fee = paymentServiceClient.getFeeFromTemplateSettingForUser(templateSettingVO, order.getAmount());
		
		Map<String, Object> fields1 = new HashMap<>();
		fields1.put("fee", fee);
		
		Bank bank1 = new Bank("/image/icon/tcb.png", "tcb", true, fields1);
		Bank bank2 = new Bank("/image/icon/msb.png", "msb", false, fields1);
		List<Bank> listBank = new ArrayList<>();
		listBank.add(bank1);
		listBank.add(bank2);
		
		
		
		return response(listBank);
	}
	
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/qrcode-va-ipn", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public ResponseEntity qrCodeVaIPN(
			@RequestHeader(name = "channel", required = true) String channel,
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
            @RequestParam(value = "receiveTime", required = true) String receiveTime,
            @RequestParam(value = "checksum", required = true) String checksum
			) throws RestException, Exception {
		
		QRCodeVAIPNRequest request = new QRCodeVAIPNRequest(mappingId, accountNumber, accountName, issuerId, issuerName, type, amount, transactionId, receiveTime);
		
		requestBody = mapper.writeValueAsString(request);
		
		
		// lôi transaction lên
		Optional<Transaction> _parentTransaction = transactionService.findById(request.getMappingId());
		if(!_parentTransaction.isPresent()) {
			throw new RestException(TransactionCode.TRANSACTION_NOT_FOUND.code, "Không tìm thấy giao dịch");
		}
		
		// nếu trạng thái giao dịch cha không phải approved -> không cho phép
		// hay có thể hiểu là chưa thu tiền thì không cho phép thực hiện
//		if(!parentTransaction.getStatus().equals(TransactionStatus.APPROVED.name()) ) {
//			throw new RestException(TransactionCode.TRANSACTION_NOT_APPROVED.code, "Giao dịch cha không phải APPROVED, không được phép thực hiện");
//		}
		
		// lôi payment lên
		Optional<Payment> _payment = paymentService.findById(request.getMappingId());
		if(!_payment.isPresent()) {
			throw new RestException(PaymentCode.PAYMENT_NOT_FOUND.code, "Không tìm thấy giao dịch thanh toán");
		}
		
		Payment payment = _payment.get();
		
		PaymentStatus paymentStatus = null;
		try {
			paymentStatus = PaymentStatus.valueOf(payment.getStatus());
		} catch (Exception e) {
			throw new RestException(CommonCode.SYSTEM_ERROR.code, "Lỗi hệ thống, trạng thái thanh toán không xác định");
		}
		if(paymentStatus == null) {
			throw new RestException(CommonCode.SYSTEM_ERROR.code, "Lỗi hệ thống, trạng thái thanh toán không xác định");
		}
		switch (paymentStatus) {
		/**
		 * Nếu trạng thái thanh toán là đã APPROVED rồi thì không được phép thực hiện
		 * có thể hiểu là toàn bộ luồng thanh toán đã thành công rồi thì không được phép thực hiện
		 */
		case APPROVED:
			throw new RestException(PaymentCode.PAYMENT_STATUS_APPROVED.code, "Giao dịch đã hoàn thành, không được phép thực hiện lại");
		case VA_QRCODE_CREATE_PENDING:
			throw new RestException(PaymentCode.VA_QRCODE_CREATE_PENDING.code, "Giao dịch đang trong quá trình tạo VA_QRCODE, chưa được phép thực hiện");
		case VA_CREATE_FAILED:
			throw new RestException(PaymentCode.VA_CREATE_FAILED.code, "Giao dịch thất bại khi tạo VA, không được phép thực hiện");
		case QRCODE_CREATE_FAILED:
			throw new RestException(PaymentCode.QRCODE_CREATE_FAILED.code, "Giao dịch thất bại khi tạo QRCode, không được phép thực hiện");
		case TXN_UPDATE_PENDING_START:
			throw new RestException(PaymentCode.TXN_UPDATE_PENDING_START.code, "Giao dịch đang xử lý, không được phép thực hiện");
		case TXN_UPDATE_PENDING_SUCCESS:
			throw new RestException(PaymentCode.TXN_UPDATE_PENDING_SUCCESS.code, "Giao dịch đang xử lý, không được phép thực hiện");
		case TXN_UPDATE_PENDING_FAILED:
			throw new RestException(PaymentCode.TXN_UPDATE_PENDING_FAILED.code, "Giao dịch đang xử lý, không được phép thực hiện");
		case TXN_PENDING:
			throw new RestException(PaymentCode.TXN_PENDING.code, "Giao dịch đang xử lý, không được phép thực hiện");
		case ORDER_PENDING:
			throw new RestException(PaymentCode.ORDER_PENDING.code, "Đơn hàng đang xử lý, không được phép thực hiện");
		default:
			break;
		}
		
		Transaction parentTransaction = _parentTransaction.get();
		
		// lôi giao dịch con lên nếu có
		List<Transaction> childTransactions = transactionService.findByParentId(parentTransaction.getId());
		
		if(amount != (parentTransaction.getAmount() + parentTransaction.getFee())) {
			payment.setStatus(PaymentStatus.AMOUNT_INVALID);
			try {
				payment = paymentService.save(payment);
			} catch (DataAccessException e) {
				log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
		        throw new SaveDataException("Lỗi cập nhật trạng thái đơn hàng! Vui lòng thử lại!");
			}
			throw new RestException(PaymentCode.AMOUNT_INVALID.code, "Số tiền không khớp, vui lòng kiểm tra lại!");
		}
		
		// lôi order lên
		Optional<Order> _order = orderService.findById(payment.getOrderId());
		if(!_order.isPresent()) {
			throw new RestException(OrderCode.ORDER_NOT_FOUND.code, "Không tìm thấy đơn hàng");
		}
		
		Order order = _order.get();
		
		if(order.getStatus().equals(OrderStatus.APPROVED.name())) {
			throw new RestException(OrderCode.ORDER_STATUS_APPROVED.code, "Đơn hàng đã hoàn thành, không được phép thực hiện lại");
		}
		
		// tìm user merchant
		String orderChannel = order.getChannel();
//		User channelUser = userService.findByUserName(orderChannel.toUpperCase());
//		if(channelUser == null) {
//			throw new RestException("099", "Không tìm thấy thông tin merchant");
//		}
		
		List<Map<String, Object>> lstBillIds = orderService.getBills(order);
		
		if(lstBillIds.size() < 1) {
			throw new RestException(OrderCode.BILL_NOT_FOUND.code, "Không tìm thấy hóa đơn");
		}
		
		// thanh toán thất bại -> tạm bỏ do không có trạng thái thất bại
//		if(!request.getStatus().equals("SUCCESS")) {
//			payment.setStatus(PaymentStatus.FAILED);
//			try {
//				payment = paymentService.save(payment);
//			} catch (DataAccessException e) {
//				log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
//		        throw new SaveDataException("Lỗi cập nhật trạng thái thanh toán! Vui lòng thử lại!");
//			}
//			
//			order.setStatus(OrderStatus.FAILED);
//			try {
//				order = orderService.save(order);
//			} catch (DataAccessException e) {
//				log.error("Lỗi khi lưu dữ liệu order: " + e.getMessage(), e);
//		        throw new SaveDataException("Lỗi cập nhật trạng thái đơn hàng! Vui lòng thử lại!");
//			}
//			
//			parentTransaction.setStatus(TransactionStatus.FAILED);
//			try {
//				parentTransaction = transactionService.save(parentTransaction);
//			} catch (DataAccessException e) {
//				log.error("Lỗi khi lưu dữ liệu transaction: " + e.getMessage(), e);
//		        throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
//			}
//		}
		
		// cập nhật payment sang ORDER_PENDING
		payment.setStatus(PaymentStatus.ORDER_PENDING);
		order.setStatus(OrderStatus.PENDING);
		try {
			order = orderService.save(order);
			payment = paymentService.save(payment);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
	        throw new SaveDataException("Lỗi cập nhật trạng thái đơn hàng! Vui lòng thử lại!");
		}
		
		// cập nhật payment sang TXN_PENDING
		payment.setStatus(PaymentStatus.TXN_PENDING);
		parentTransaction.setStatus(TransactionStatus.PENDING);
		try {
			parentTransaction = transactionService.save(parentTransaction);
			payment = paymentService.save(payment);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
	        throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
		}
		
		// bắt đầu thu tiền giao dịch cha
		// ghi nợ fromUser = emoney >> thu của user amount + fee của emoney
		int affectedRow = walletService.updateBalanceProc(- parentTransaction.getAmount() - parentTransaction.getFee(), parentTransaction.getFromUserId(), parentTransaction.getId());
		if(affectedRow < 1) {
			// ????
			throw new RestException(WalletCode.TRANSACTION_ERROR.code, "Lỗi khi xử lý giao dịch!");
		}
		// ghi có toUser: vitapay >> trả cho vitapay amount + fee
		affectedRow = walletService.updateBalanceProc(+ parentTransaction.getAmount() + parentTransaction.getFee(), parentTransaction.getToUserId(), parentTransaction.getId());
		if(affectedRow < 1) {
			// ???
			throw new RestException(WalletCode.TRANSACTION_ERROR.code, "Lỗi khi xử lý giao dịch!");
		}
		
		if(childTransactions.size() > 0) {
			/**
			 * Thu tiền gd con: gd thu phí merchant
			 */
			for(Transaction childTransaction: childTransactions) {
				affectedRow = walletService.updateBalanceProc(- childTransaction.getAmount() - childTransaction.getFee(), childTransaction.getFromUserId(), childTransaction.getId());
				if(affectedRow < 1) {
					// ????
					throw new RestException(WalletCode.TRANSACTION_ERROR.code, "Lỗi khi xử lý giao dịch!");
				}
				// ghi có toUser: vitapay >> trả cho vitapay amount + fee
				affectedRow = walletService.updateBalanceProc(+ childTransaction.getAmount() + childTransaction.getFee(), childTransaction.getToUserId(), childTransaction.getId());
				if(affectedRow < 1) {
					// ???
					throw new RestException(WalletCode.TRANSACTION_ERROR.code, "Lỗi khi xử lý giao dịch!");
				}
			}
			
		}
		
		// update giao dịch cha sang thành công và payment sang thành công do đã thu tiền thành công
		parentTransaction.setStatus(TransactionStatus.APPROVED);
		payment.setStatus(PaymentStatus.APPROVED);
		try {
			parentTransaction = transactionService.save(parentTransaction);
			payment = paymentService.save(payment);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
	        throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
		}
		
		
		Transaction childTransaction = null;
		
		
		String orderType = order.getType();
		String method = Method.QRCODE_VA.name();
		String parentId = parentTransaction.getId();
		
		Long fromUserId = parentTransaction.getToUserId();
		Long toUserId = order.getMerchantId();
		Long fee = 0L; // cần tính toán fee ???
		String feeType = FeeType.FREE.name();	// dựa theo cấu hình fee
		String transferType = TransferType.INSTANT.name();
		
		
		
		for(Map<String, Object> bill: lstBillIds) {
			long billAmount = Long.parseLong(bill.get(FormatType.CURRENCY.name()).toString());
			long cost = 0L;
			// tính chiết khấu nhà cung cấp cho vitapay
			List<ProductCost> listProductCost = paymentServiceClient.getProductCostFromProvider(order.getProvider().getName(), order.getProviderCode());
			listProductCost = paymentServiceClient.getProductCostMinMaxBetween(listProductCost, billAmount);
			
			ProductCost productCost = paymentServiceClient.getProductCostHightestPriority(listProductCost);
			
			if(productCost.isDirect() && productCost.getPrice() != null && productCost.getPrice() > 0) {
				cost = productCost.getPrice();
			}

			
			
//			Long amount = billAmount;
			
			
			TransactionCreateResponse transactionCreateResponse = transactionServiceClient.create(order.getId(), parentTransaction.getBankCode(), orderChannel, fromUserId, toUserId, billAmount, fee, feeType, transferType, method, orderType, parentId);
			if(!transactionCreateResponse.getStatus().equals(JCode.SUCCESS)) {
				throw new RestException(transactionCreateResponse.getStatus(), transactionCreateResponse.getMessage());
			}
			
			// bắt đầu xử lý giao dịch con
			childTransaction = transactionCreateResponse.getData();
			childTransaction.setStatus(TransactionStatus.PENDING);
			try {
				childTransaction = transactionService.save(childTransaction);
			} catch (DataAccessException e) {
				log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
		        throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
			}
			
			if(childTransaction == null) {
				throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
			}
			
			// tạo invoice, cập nhật invoice sang pending
			Invoice invoice = new Invoice(childTransaction, order);
			invoice.setStatus(InvoiceStatus.CREATED);
			invoice.setBillId(bill.getOrDefault(FormatType.BILLID.name(), null).toString());
			try {
				invoice = invoiceService.save(invoice);
			} catch (DataAccessException e) {
				log.error("Lỗi khi lưu dữ liệu invoice: " + e.getMessage(), e);
		        throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
			}
			
			// chuẩn bị gạch nợ với nhà cung cấp
			invoice.setStatus(InvoiceStatus.PENDING);
			try {
				invoice = invoiceService.save(invoice);
			} catch (DataAccessException e) {
				log.error("Lỗi khi lưu dữ liệu invoice: " + e.getMessage(), e);
		        throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
			}
			
			// bắt đầu kêu nhà cung cấp trả sản phẩm cho user
			ApprovePaymentResponse response = vitapayServiceClient.approvePayment(payment);
			if(response == null) {
				throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT.code, "Lỗi khi thực hiện giao dịch xóa nợ!. NCC phản hồi NULL. Cần tra soát lại với NCC: " + order.getProvider().getName() + " - " + childTransaction.getId());
			}
			if(!response.getStatus().equals(JCode.SUCCESS)) {
				throw new RestException(response.getStatus(), response.getMessage());
			}
			
			// thành công gạch nợ với nhà cung cấp
			invoice.setStatus(InvoiceStatus.APPROVED);
			try {
				invoice = invoiceService.save(invoice);
			} catch (DataAccessException e) {
				log.error("Lỗi khi lưu dữ liệu invoice: " + e.getMessage(), e);
		        throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
			}
			
			// bắt đầu thu tiền giao dịch con
			// ghi nợ fromUser = vitapay >> thu tiền của vitapay amount
			affectedRow = walletService.updateBalanceProc(- childTransaction.getAmount() - cost, childTransaction.getFromUserId(), childTransaction.getId());
			if(affectedRow < 1) {
				// ????
				throw new RestException(WalletCode.TRANSACTION_ERROR.code, "Lỗi khi xử lý giao dịch!");
			}
			// ghi có toUser: merchant_id >> trả cho nhà cung cấp amount
			affectedRow = walletService.updateBalanceProc(+ childTransaction.getAmount() + cost, childTransaction.getToUserId(), childTransaction.getId());
			if(affectedRow < 1) {
				// ???
				throw new RestException(WalletCode.TRANSACTION_ERROR.code, "Lỗi khi xử lý giao dịch!");
			}
			
			// xong giao dịch
			childTransaction.setStatus(TransactionStatus.APPROVED);
			try {
				childTransaction = transactionService.save(childTransaction);
			} catch (DataAccessException e) {
				log.error("Lỗi cập nhật trạng thái giao dịch! Tuy nhiên đã trả sản phẩm thành công!: " + e.getMessage(), e);
		        throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED.code, "Lỗi cập nhật dữ liệu! Tuy nhiên đã trả sản phẩm thành công!");
			}
		}
		
		order.setStatus(OrderStatus.APPROVED);
		payment.setStatus(PaymentStatus.APPROVED);
		try {
			order = orderService.save(order);
			payment = paymentService.save(payment);
		} catch (DataAccessException e) {
			log.error("Lỗi cập nhật trạng thái giao dịch! Tuy nhiên đã trả sản phẩm thành công!: " + e.getMessage(), e);
	        throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED.code, "Lỗi cập nhật dữ liệu! Tuy nhiên đã trả sản phẩm thành công!");
		}
		
		return response(order);
	}
	
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/request-qrcode-va", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity qrCodeRequest(
			@RequestHeader(name = "channel", required = true) String channel,
			@Valid @RequestBody QRCodeRequest request
			) throws RestException, Exception {
		requestBody = mapper.writeValueAsString(request);
		
		/**
		 * Get order
		 * Validate lại order : to-do? cần làm gì? validate gì? -- chưa validate gì mới chỉ lấy order ra.
		 */
		OrderResponse orderResponse = orderServiceClient.getOrderById(request.getOrderId());
		if(!orderResponse.getStatus().equals(JCode.SUCCESS)) {
			throw new RestException(orderResponse.getStatus(), "Khởi tạo giao dịch không thành công. Vui lòng thử lại!");
		}
		Order order = orderResponse.getData();
		
		User channelUser = userService.findByUserName(order.getChannel().toUpperCase());
		if(channelUser == null) {
			throw new RestException("099", "Không tìm thấy thông tin merchant");
		}
		
		/** 
		 * gọi sang transaction service khởi tạo giao dịch
		 * khởi tạo thành công	-> update payment status -> TXN_CREATED_SUCCESS
		 * khởi tạo thất bại	-> update payment status -> TXN_CREATED_FAILED
		 */
		Long fromUserId = emoneyUserId; // cần get User ra
		Long toUserId = vitapayUserId; // cần get User ra
		Long userFee = 0L; // fee user chịu
		Long merchantFee = 0L; // fee merchant chịu
		String method = Method.QRCODE_VA.name();
		Long orderAmount = order.getAmount();
		
		// tính toán fee
		// 1. tìm cấu hình theo kênh thanh toán
		TemplateSettingVO templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(method, orderAmount, order.getChannel());
		if(templateSettingVO != null) {
			userFee = paymentServiceClient.getFeeFromTemplateSettingForUser(templateSettingVO, orderAmount);
			merchantFee = paymentServiceClient.getFeeFromTemplateSettingForMerchant(templateSettingVO, orderAmount);
		}
		
		String feeType = FeeType.FREE.name();	// dựa theo cấu hình fee
		
		if(userFee > 0) {
			feeType = FeeType.SENDER.name();
		}
		
		String transferType = TransferType.INSTANT.name();
		
		String type = order.getType();
		String orderChannel = order.getChannel();
		TransactionCreateResponse transactionCreateResponse = transactionServiceClient.create(request.getOrderId(), request.getBankCode(), orderChannel, fromUserId, toUserId, orderAmount, userFee, feeType, transferType, method, type, null);
		if(!transactionCreateResponse.getStatus().equals(JCode.SUCCESS)) {
			throw new RestException(transactionCreateResponse.getStatus(), transactionCreateResponse.getMessage());
		}
		Transaction transaction = transactionCreateResponse.getData();
		
		/**
		 * Khởi tạo giao dịch con thu phí của merchant
		 */
		if(merchantFee > 0) {
			fromUserId = channelUser.getId(); // cần get User ra
			toUserId = vitapayUserId; // cần get User ra
			TransactionCreateResponse transactionMerchantFeeCreateResponse = transactionServiceClient.create(request.getOrderId(), request.getBankCode(), orderChannel, fromUserId, toUserId, merchantFee, 0L, FeeType.FREE.name(), transferType, method, TransactionType.FEE.name(), transaction.getId());
			if(!transactionMerchantFeeCreateResponse.getStatus().equals(JCode.SUCCESS)) {
				throw new RestException(transactionMerchantFeeCreateResponse.getStatus(), transactionMerchantFeeCreateResponse.getMessage());
			}
		}
		

		/** 
		 * khởi tạo payment db với method VA
		 * insert payment có status = CREATED
		 */
		Payment payment = new Payment(transaction);
		payment.setStatus(PaymentStatus.CREATED);
		payment.setPayerEmail(request.getEmail());
		payment.setPayerPhone(request.getPhone());
		payment.setPayerIdentity(request.getIdNo());
		payment.setPayerId(order.getPayerId());
		
		try {
			payment = paymentService.save(payment);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
	        throw new SaveDataException("Khởi tạo giao dịch không thành công. Vui lòng thử lại!");
		}
		
		/**
		 * Chuẩn bị gọi sang EMoney tạo VA và QRCode
		 */
		payment.setStatus(PaymentStatus.VA_QRCODE_CREATE_PENDING);
		String 	requestId = java.util.UUID.randomUUID().toString();
		requestId = EMoneyConst.VA_QRCODE_PREFIX_REQUEST_ID.value + Utils.generateTransactionCode(10);
		log.info("requestId generated: {}", requestId);
		payment.setAuthorizationId(requestId);
		try {
			payment = paymentService.save(payment);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
	        throw new SaveDataException("Khởi tạo giao dịch không thành công. Vui lòng thử lại!");
		}
		
		/**
		 * Gọi sang EMoney tạo QRCode và VA
		 */
		String mappingId = payment.getId();
		int qrCodeExpiryTime = templateSettingVO.getTemplateMerchantMapping().getQrCodeExpiryTime();
		QRCodeEMoneyResponse responseEMoney = emoneyServiceClient.requestQRCodeVA(requestId, mappingId, transaction.getAmount() + transaction.getFee(), request.getBankCode().toUpperCase(), "", request.getFullName(), request.getEmail(), request.getPhone(), request.getIdNo(), qrCodeExpiryTime);
		if(responseEMoney == null) {
			try {
				payment.setStatus(PaymentStatus.VA_CREATE_FAILED);
				payment = paymentService.save(payment);
				
				transaction.setStatus(TransactionStatus.FAILED);
				transaction = transactionService.save(transaction);
				
				throw new RestException(PaymentCode.VA_CREATE_FAILED.code, "Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
			} catch (DataAccessException e) {
				log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
		        throw new SaveDataException("Khởi tạo giao dịch không thành công. Vui lòng thử lại!");
			} catch (RestException e) {
				throw e;
			} catch (Exception e) {
				throw e;
			}
		}
		// xử lý các trường hợp lỗi
		if(!responseEMoney.getCode().equals("SUC")) {
			switch (responseEMoney.getCode()) {
			case "???":
				log.error("Lỗi khi tạo VA...");
				
				try {
					payment.setStatus(PaymentStatus.VA_CREATE_FAILED);
					payment = paymentService.save(payment);
					
					transaction.setStatus(TransactionStatus.FAILED);
					transaction = transactionService.save(transaction);
				} catch (DataAccessException e) {
					log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
			        throw new SaveDataException("Khởi tạo giao dịch không thành công. Vui lòng thử lại!");
				}
				
				throw new RestException(PaymentCode.VA_CREATE_FAILED.code, "Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
			case "????":
				log.error("Lỗi khi tạo QRCode...");
				
				try {
					payment.setStatus(PaymentStatus.QRCODE_CREATE_FAILED);
					payment = paymentService.save(payment);
					
					transaction.setStatus(TransactionStatus.FAILED);
					transaction = transactionService.save(transaction);
				} catch (DataAccessException e) {
					log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
			        throw new SaveDataException("Khởi tạo giao dịch không thành công. Vui lòng thử lại!");
				}
				
				throw new RestException(PaymentCode.QRCODE_CREATE_FAILED.code, "Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
	
			default:
				throw new RestException(PaymentCode.QRCODE_CREATE_FAILED.code, "Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
			}
			
		} else {
			if(responseEMoney.getResources().size() < 1) {
				throw new RestException(PaymentCode.QRCODE_CREATE_FAILED.code, "Lỗi trong quá trình tạo mã nạp tiền. Vui lòng thử lại!");
			}
		}
		
		// khởi tạo payment + transaction thành công, khởi tạo VA và QRCode thành công
		try {
			log.info("Khởi tạo VA_QRCode thành công! Cập nhật trạng thái payment > VA_QRCODE_CREATED_SUCCESS");
			payment.setStatus(PaymentStatus.VA_QRCODE_CREATED_SUCCESS);
			payment = paymentService.save(payment);
			
			// tạm bỏ discount khi dùng VA
			order.setDiscount(null);
			order = orderService.save(order);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
	        throw new SaveDataException("Khởi tạo giao dịch không thành công. Vui lòng thử lại!");
		}
		
		log.info("resp: {}", mapper.writeValueAsString(response(responseEMoney).getBody()));
		LocalDateTime currentDateTime = LocalDateTime.now();
        LocalDateTime newDateTime = currentDateTime.plusMinutes(templateSettingVO.getTemplateMerchantMapping().getOperationExpiryTime());
        Date date = Date.from(newDateTime.atZone(ZoneId.systemDefault()).toInstant());
		responseEMoney.setOperationExpiryDateTime(date);
		responseEMoney.setOperationExpiryTime(templateSettingVO.getTemplateMerchantMapping().getOperationExpiryTime());
		responseEMoney.setTransaction(transaction);
		return response(responseEMoney);
	}
}
