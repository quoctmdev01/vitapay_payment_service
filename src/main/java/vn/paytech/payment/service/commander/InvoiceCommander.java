package vn.paytech.payment.service.commander;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.client.InvoiceServiceClient;
import vn.paytech.payment.client.VitapayWalletApiServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JCode.WalletCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.FormatType;
import vn.paytech.payment.common.JConstants.InvoiceStatus;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.Rest;
import vn.paytech.payment.io.TransactionCreateRequest;
import vn.paytech.payment.io.vitapay.ApprovePaymentResponse;
import vn.paytech.payment.service.InvoiceService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;

@Service
public class InvoiceCommander {

	private static final Logger logger = LoggerFactory.getLogger(InvoiceCommander.class);

	@Autowired
	private OrderService orderService;

	@Autowired
	private InvoiceService invoiceService;

	@Autowired
	private TransactionService transactionService;

	@Autowired
	private VitapayWalletApiServiceClient vitapayServiceClient;

	@Autowired
	private InvoiceServiceClient invoiceServiceClient;

	@Autowired
	private CommandExecutorService transactionalExecutorService;

	@Autowired
	private PaymentCommander paymentCommander;

	/**
	 * Khởi tạo, Persist Invoice & Transaction với nhà cung cấp
	 * 
	 * @param invoices          : List trống, sẽ được fill đủ khi tạo thành công
	 * @param parentTransaction : Transaction cha
	 * @param order             : Order
	 */
	// @formatter:off
	public NamedCommand<Void> doCreateInvoiceAndTransaction(final List<Invoice> invoices, final Transaction parentTransaction, final Order order) {
	// @formatter:on
		return Commands.withName(() ->"Create và Persist Invoice & Child Transaction").command(() -> {
			List<Map<String, Object>> listBills = orderService.getBills(order);
			if (listBills.isEmpty()) {
				throw new RestException(OrderCode.BILL_NOT_FOUND, "Không tìm thấy hóa đơn");
			}

			Transaction childTransaction = null;

			String orderType = order.getType();
			String parentId = parentTransaction.getId();

			Long fromUserId = parentTransaction.getToUserId();
			Long toUserId = order.getMerchantId();
			Long fee = 0L; // cần tính toán fee ???
			String method = parentTransaction.getMethod();
			String feeType = FeeType.FREE.name(); // dựa theo cấu hình fee
			String transferType = TransferType.INSTANT.name();

			invoices.clear();

			for (Map<String, Object> billData : listBills) {
				long billAmount = Long.parseLong(billData.get(FormatType.CURRENCY.name()).toString());
				String billId = billData.getOrDefault(FormatType.BILLID.name(), null).toString();

				// tạo pending transaction
				childTransaction = transactionService.create(new TransactionCreateRequest(order.getId(),
						parentTransaction.getBankCode(), order.getChannel(), fromUserId, toUserId, billAmount, fee,
						feeType, transferType, TransactionStatus.PROCESSING, method, orderType, parentId));

				// tạo pending invoice
				Invoice invoice = new Invoice(childTransaction, order);
				invoice.setStatus(InvoiceStatus.PROCESSING);
				invoice.setBillId(billId);
				invoice = invoiceService.save(invoice);

				invoices.add(invoice);
			}
			return null;
		});
	}

	// @formatter:off
	public NamedCommand<Void> doUpdateInvoiceStatus(Invoice invoice, InvoiceStatus status) {
		return Commands.withName(() ->"Update Invoice[" + invoice.getId() + "] status -> " + status.name()).command(() -> {
			invoice.setUpdateDate(new Date());
			if (invoiceService.updateInvoiceStatus(invoice.getId(), status, InvoiceStatus.valueOf(invoice.getStatus()), invoice.getUpdateDate()) != 1) {
				logger.error("Update invoice status failed. Id : {}, Current Status : {}, Incoming Status : {}", invoice.getId(), invoice.getStatus(), status.name());
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
			invoice.setStatus(status);
			return null;
		});
	}
	// @formatter:on

	public NamedCommand<Void> doApproveInvoice(final Invoice invoice, final Payment payment) {
		return Commands.withName(() ->"Approve Invoice[" + invoice.getId() + "]").command(() -> {
			ApprovePaymentResponse response = vitapayServiceClient.approvePayment(payment);
			if (response == null) {
				throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT,
						"Lỗi khi thực hiện giao dịch xóa nợ!. NCC phản hồi NULL. Cần tra soát lại với NCC, Invoice id : "
								+ invoice.getId());
			}
			if (!response.getStatus().equals(CommonCode.OK.getCode())
					|| !response.getData().getStatus().equals(OrderStatus.APPROVED.name())) {
				throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Pay bill failed.");
			}
			return null;
		});
	}

	public NamedCommand<Void> doCancelInvoice(String invoiceId) throws Exception {
		return Commands.withName(() ->"Hủy sang nhà cung cấp Invoice[" + invoiceId + "]").command(() -> {
			Rest<?> response = invoiceServiceClient.revertInvoice(invoiceId);

			if (response == null) {
				throw new PendingResultRestException(WalletCode.INVOICE_SERVICE_CONNECTION_TIMEOUT,
						"Mất kết nối với hệ thống hủy hóa đơn, vui lòng thử lại sau.");
			}

			switch (response.getStatus()) {
			case "000":
			case "804": // INVOICE_REFUNDED
				break;
			case "003": // NOT_FOUND
			case "009": // FEATURE_NOT_AVAILABLE
			case "802": // INVOICE_NOT_FOUND
			case "803": // INVOICE_STATUS_INVALID
				throw new FailureResultRestException(WalletCode.INVOICE_SERVICE_FAILED_RESULT,
						"Hệ thống trả về mã lỗi thất bại (" + response.getStatus() + ") khi hủy hóa đơn.");
			case "414": // MERCHANT_CUSTOMER_NOT_FOUND
			case "603": // PROVIDER_FAILED_RESULT
			case "604": // PROVIDER_INVOICE_NOT_FOUND
			case "701": // CANCEL_FAILED_BY_TIME_INVALID
				throw new PendingResultRestException(WalletCode.INVOICE_SERVICE_FAILED_RESULT,
						"Nhà cung cấp trả về kết quả thất bại (" + response.getStatus() + ") khi hủy hóa đơn.");
			case "602": // PROVIDER_RESPONSE_ERROR
			case "606": // PROVIDER_PENDING_RESULT
				throw new PendingResultRestException(WalletCode.INVOICE_SERVICE_PENDING_RESULT,
						"Nhà cung cấp trả về kết quả pending (" + response.getStatus()
								+ ") khi hủy hóa đơn, hãy thử lại sau.");
			default:
				throw new PendingResultRestException(WalletCode.INVOICE_SERVICE_UNDEFINED_RESULT,
						"Hệ thống trả về mã lỗi chưa xác định (" + response.getStatus() + ") khi hủy hóa đơn.");
			}
			return null;
		});
	}

	/**
	 * Gạch hóa đơn sang nhà cung cấp. Nên execute thủ công KHÔNG sử dụng executor
	 */
	// @formatter:off
	public NamedCommand<Void> doApproveInvoices(List<Invoice> invoices, Payment payment) {
		return Commands.withName(() -> "PAY BILL : Approve " + invoices.size() +" Invoices, with Payment[" + payment.getId() + "], Order[" + payment.getOrderId() + "]").command(() -> {
			Transaction transaction = null;
			for (Invoice invoice : invoices) {
				transaction = transactionService.findById(invoice.getId());
				switch (TransactionStatus.valueOf(transaction.getStatus())) {
				case APPROVED:
					continue;
				case PROCESSING:
					transactionalExecutorService.transactional().execute(
							paymentCommander.doUpdateTransactionStatus(transaction, TransactionStatus.PENDING),
							doUpdateInvoiceStatus(invoice, InvoiceStatus.PENDING)
					);
				case PENDING:
					transactionalExecutorService.transactional().execute(
							doApproveInvoice(invoice, payment)
					);
					break;
				default:
					throw new RestException(TransactionCode.TRANSACTION_STATUS_INVALID);
				}
			}
			return null;
		});
	}
	// @formatter:on
}
