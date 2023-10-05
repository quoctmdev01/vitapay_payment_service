package vn.paytech.payment.service.command;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.client.VitapayWalletApiServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.FormatType;
import vn.paytech.payment.common.JConstants.InvoiceStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.TransactionCreateRequest;
import vn.paytech.payment.io.vitapay.ApprovePaymentResponse;
import vn.paytech.payment.service.InvoiceService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.TransactionService;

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

	/**
	 * Khởi tạo, Persist Invoice & Transaction với nhà cung cấp
	 * 
	 * @param invoices          : List trống, sẽ được fill đủ khi tạo thành công
	 * @param parentTransaction : Transaction cha
	 * @param order             : Order
	 */
	// @formatter:off
	public NamedCommand doCreateInvoiceAndTransaction(final List<Invoice> invoices, final Transaction parentTransaction, final Order order) {
	// @formatter:on
		return new NamedCommand("Create và Persist Invoice & Child Transaction", () -> {
			List<Map<String, Object>> listBills = orderService.getBills(order);
			if (listBills.isEmpty()) {
				throw new RestException(OrderCode.BILL_NOT_FOUND, "Không tìm thấy hóa đơn");
			}

			logger.info("Đang create {} Child Transaction và Invoice", listBills.size());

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
		});
	}

	// @formatter:off
	public NamedCommand doUpdateInvoiceStatus(Invoice invoice, InvoiceStatus status) {
		return new NamedCommand("Update Invoice[" + invoice.getId() + "] status -> " + status.name(), () -> {
			invoice.setUpdateDate(new Date());
			if (invoiceService.updateInvoiceStatus(invoice.getId(), status, InvoiceStatus.valueOf(invoice.getStatus()), invoice.getUpdateDate()) != 1) {
				logger.error("Update invoice status failed. Id : {}, Current Status : {}, Incoming Status : {}", invoice.getId(), invoice.getStatus(), status.name());
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
			invoice.setStatus(status);
		});
	}
	// @formatter:on

	public NamedCommand doApproveInvoice(final Invoice invoice, final Payment payment) {
		return new NamedCommand("Approve Invoice[" + invoice.getId() + "]", () -> {
			ApprovePaymentResponse response = vitapayServiceClient.approvePayment(payment);
			if (response == null) {
				throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT,
						"Lỗi khi thực hiện giao dịch xóa nợ!. NCC phản hồi NULL. Cần tra soát lại với NCC, Invoice id : "
								+ invoice.getId());
			}
			if (!response.getStatus().equals(CommonCode.OK.getCode())) {
				throw new RestException(response.getStatus(), response.getMessage());
			}
		});
	}

}
