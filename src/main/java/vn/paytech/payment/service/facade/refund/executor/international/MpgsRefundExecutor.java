package vn.paytech.payment.service.facade.refund.executor.international;

import java.util.Calendar;
import java.util.Date;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JConstants.TransactionRefundOperation;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.mpgs.ApprovePaymentResponseDto;
import vn.paytech.payment.io.mpgs.TransactionRefundResponseDto;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.payment.mpgs.connect.MpgsConnect;
import vn.paytech.payment.service.facade.refund.executor.DefaultRefundExecutor;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateData;
import vn.paytech.payment.utils.AssertUtil;

@Service
public class MpgsRefundExecutor extends DefaultRefundExecutor {

	@Autowired
	protected MpgsConnect mpgsConnect;

	@Autowired
	protected PaymentService paymentService;
	
	@Value("${outbox.refund.retrieve.mpgs.enable:false}")
	protected boolean enableAutoRetrieve;
	
	@Value("${outbox.refund.enable:false}")
	protected boolean enableOutboxRefundRetrieve;

	@Override
	protected NamedCommand<Void> doCancelWithBank(TransactionRefundRequest refundRequest) {
		Payment payment = paymentService.findById(refundRequest.getTransactionId());
		return refundRequest.getOperation() == TransactionRefundOperation.REFUND ? doRefundMpgs(refundRequest, payment)
				: doVoidMpgs(refundRequest, payment);
	}

	@Override
	protected NamedCommand<Void> doRetrieveCancelResultWithBank(TransactionRefundRequest refundRequest) {
		return Commands.withName("[MPGS REFUND] Retrieve Refund Result.").command(() -> {
			Payment payment = paymentService.findById(refundRequest.getTransactionId());
			ApprovePaymentResponseDto response = mpgsConnect.retrieveTransaction(payment, refundRequest.getRefundRequestId());
			AssertUtil.notNull(response, ProviderCode.PROVIDER_CONNECT_TIMEOUT);
			// @formatter:off
			switch (response.getResult()) {
			case "SUCCESS":
				AssertUtil.isTrue(
						response.getTransaction().getAmount() == refundRequest.getAmount() + refundRequest.getUserFee(),
						ProviderCode.PROVIDER_RESPONSE_ERROR, 
						"Lệch số tiền thanh toán."
				);
				return null;
			case "FAILURE":
				throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, "Mpgs Retrieve Payment Result : " + response.getResult());
	
			default:
				throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT, "Mpgs Retrieve Payment Result : " + response.getResult());
			}
			// @formatter:on
		});
	}

	/**
	 * Hoàn tiền MPGS
	 */
	private NamedCommand<Void> doRefundMpgs(TransactionRefundRequest refundRequest, Payment payment) {
		// @formatter:off
		return Commands.withName("[MPGS REFUND] Refund Mpgs Transaction[" + payment.getId() + "] : Order[" + refundRequest.getOrderId() + "] with Refund[" + refundRequest.getId() + "], Amount[" + refundRequest.getAmount() + "]").command(() -> {
			TransactionRefundResponseDto response = mpgsConnect.refundPayment(payment, refundRequest.getRefundRequestId(), refundRequest.getAmount() + refundRequest.getUserFee());
			switch (Optional.ofNullable(response.getResult()).orElse("")) {
			case "SUCCESS":
				break;
			case "FAILURE":
				throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, "MPGS trả về kết quả thất bại khi hoàn tiền.");
			default:
				throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT, "MPGS trả về kết quả pending khi hoàn tiền.");
			}
			return null;
		});
		// @formatter:on
	}

	/**
	 * Hủy giao dịch MPGS
	 */
	private NamedCommand<Void> doVoidMpgs(TransactionRefundRequest refundRequest, Payment payment) {
		// @formatter:off
		return Commands.withName("[MPGS REFUND] Void Mpgs Transaction[" + payment.getId() + "] : Order[" + refundRequest.getOrderId() + "] with Void[" + refundRequest.getId() + "]").command(() -> {
			TransactionRefundResponseDto response = mpgsConnect.voidPayment(payment, refundRequest.getRefundRequestId());
			switch (Optional.ofNullable(response.getResult()).orElse("")) {
			case "SUCCESS":
				break;
			case "FAILURE":
				throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, "MPGS trả về kết quả thất bại khi hủy giao dịch.");
			default:
				throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT, "MPGS trả về kết quả pending khi hủy giao dịch.");
			}
			return null;
		});
		// @formatter:on
	}

	/**
	 * Kiểm tra Hoàn hoặc Hủy sang MPGS
	 * 
	 * @return RefundOperation : VOID hoặc REFUND
	 */
	@Override
	protected TransactionRefundOperation getRefundOperation(TransactionAggregateData transactionAggregateData) {
//		Payment payment = paymentService.findById(transactionAggregateData.getParentTransaction().getId());
//		if (isBeforeCutOff(payment.getUpdateDate())
//				&& transactionAggregateData.getTransactionRefundRequest().getAmount()
//						+ transactionAggregateData.getTransactionRefundRequest().getUserFee() == payment.getAmount()) {
//			return TransactionRefundOperation.VOID;
//		}
		return TransactionRefundOperation.REFUND;
	}

	/**
	 * Kiểm tra thời gian Cut Off MPGS
	 */
	protected boolean isBeforeCutOff(Date date) {
		// @formatter:off
		Calendar cal1 = Calendar.getInstance();
		Calendar cal2 = Calendar.getInstance();
		cal1.setTime(date);
		// 23h59ph00s -> sang ngày hôm sau
		cal2.setTime(new Date(new Date().getTime() + 60000));
		return cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR) && cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR);
		// @formatter:on
	}

	@Override
	protected boolean enableAutoRetrieveRefund() {
		return enableAutoRetrieve && enableOutboxRefundRetrieve;
	}
	
}
