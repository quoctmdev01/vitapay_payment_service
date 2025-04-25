package vn.paytech.payment.service.facade.refund.executor.international;

import java.util.Date;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JConstants.TransactionRefundOperation;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.FptPayConnect;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRefundParam;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRefundResponse;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRetrieveRefundParam;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund.FptPayRetrieveRefundResponse;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.refund.executor.DefaultRefundExecutor;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateData;

@Service
public class FptPayRefundExecutor extends DefaultRefundExecutor {

	@Autowired
	protected FptPayConnect fptPayConnect;

	@Autowired
	protected PaymentService paymentService;

	@Value("${scheduling.refund-retrieve.retryable-time:300000}")
	protected long retryableTime;

	@Override
	protected NamedCommand<Void> doCancelWithBank(TransactionRefundRequest refundRequest) {
		Payment payment = paymentService.findById(refundRequest.getTransactionId());
		return doRefund(refundRequest, payment);
	}

	@Override
	protected NamedCommand<Void> doRetrieveCancelResultWithBank(TransactionRefundRequest refundRequest) {
		// @formatter:off
		return Commands.withName("[FptPay RETRIEVE REFUND] Retrieve Refund.").command(() -> {
			FptPayRetrieveRefundResponse response = fptPayConnect.retrieveRefund(FptPayRetrieveRefundParam.builder().id(refundRequest.getId()).paymentId(refundRequest.getTransactionId()).build());
			switch (Optional.ofNullable(response.getStatus()).orElse(999)) {
			case 600:
				return null;
			case 602:
				throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT);
			default:
				break;
			}
			throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT, "FptPay trả về kết quả pending khi hoàn tiền.");
		});
		// @formatter:on
	}

	private NamedCommand<Void> doRefund(TransactionRefundRequest refundRequest, Payment payment) {
		// @formatter:off
		return Commands.withName("[FptPay REFUND] Refund Transaction[" + payment.getId() + "] : Order[" + refundRequest.getOrderId() + "] with Refund[" + refundRequest.getId() + "], Amount[" + refundRequest.getAmount() + "]").command(() -> {
			FptPayRefundResponse response = fptPayConnect.refund(FptPayRefundParam.builder().id(refundRequest.getId()).paymentId(payment.getId()).amount(refundRequest.getAmount() + refundRequest.getUserFee()).total((refundRequest.getAmount() + refundRequest.getUserFee()) == payment.getAmount()).build());
			switch (Optional.ofNullable(response.getResultCode()).orElse("")) {
			case "200":
				break;
			case "701":
			case "702":
			case "703":
			case "704":
			case "705":
			case "707":
			case "708":
			case "709":
			case "710":
			case "711":
			case "712":
			case "713":
			case "714":
			case "715":
			case "716":
			case "726":
			case "721":
			case "723":
				throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT);
			default:
				break;
			}
			throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT, "FptPay trả về kết quả pending khi hoàn tiền.");
		});
		// @formatter:on
	}

	@Override
	protected TransactionRefundOperation getRefundOperation(TransactionAggregateData transactionAggregateData) {
		return TransactionRefundOperation.REFUND;
	}

	@Override
	protected void setUpRetry(TransactionRefundRequest refundRequest) {
		refundRequest.setRetryableTime(new Date(new Date().getTime() + retryableTime));
		commandExecutorService.transactional().execute(doPersistTransactionRefundRequest(refundRequest));
	}

}
