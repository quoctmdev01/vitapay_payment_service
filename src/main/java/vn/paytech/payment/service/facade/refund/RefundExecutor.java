package vn.paytech.payment.service.facade.refund;

import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;

public interface RefundExecutor {

	/**
	 * Tạo TransactionRefundRequest
	 */
	public TransactionRefundRequest requestRefundTransaction(RefundRequest refundRequest) throws Exception;

	/**
	 * Hủy hóa đơn và hủy với bank
	 */
	public TransactionRefundRequest confirmRefundTransaction(TransactionRefundRequest refundRequest) throws Exception;

	/**
	 * Xử lý giao dịch hoàn
	 */
	public TransactionRefundRequest approveRefundTransaction(TransactionRefundRequest refundRequest) throws Exception;

	/**
	 * Tạo & Xử lý TransactionRefundRequest
	 */
	public TransactionRefundRequest executeRefundTransaction(TransactionRefundRequest refundRequest) throws Exception;

	/**
	 * Reject TransactionRefundRequest
	 */
	public TransactionRefundRequest rejectRefundTransaction(TransactionRefundRequest refundRequest) throws Exception;
	
	/**
	 * Retrieve TransactionRefundRequest
	 */
	public TransactionRefundRequest retrieveRefundTransaction(TransactionRefundRequest refundRequest) throws Exception;
	
}
