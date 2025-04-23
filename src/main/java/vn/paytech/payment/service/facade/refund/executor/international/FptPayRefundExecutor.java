package vn.paytech.payment.service.facade.refund.executor.international;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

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
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.refund.executor.DefaultRefundExecutor;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateData;
import vn.paytech.payment.utils.CommonUtils;

@Service
public class FptPayRefundExecutor extends DefaultRefundExecutor {

	@Autowired
	protected FptPayConnect fptPayConnect;

	@Autowired
	protected PaymentService paymentService;

	@Override
	protected NamedCommand<Void> doCancelWithBank(TransactionRefundRequest refundRequest) {
		Payment payment = paymentService.findById(refundRequest.getTransactionId());
		return doRefund(refundRequest, payment);
	}

	@Override
	protected NamedCommand<Void> doRetrieveCancelResultWithBank(TransactionRefundRequest refundRequest) {
		// @formatter:off
		return Commands.withName("[FptPay RETRIEVE REFUND] Retrieve Refund.").command(() -> {
			if(!StringUtils.hasText(refundRequest.getRefundResponseId())) {
				throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT, "Không thể truy vấn giao dịch hoàn tiền.");
			}
			FptPayRetrieveRefundResponse response = fptPayConnect.retrieveRefund(FptPayRetrieveRefundParam.builder().id(CommonUtils.getNumericUUID()).refundId(Long.valueOf(refundRequest.getRefundResponseId())).paymentId(refundRequest.getTransactionId()).build());
			switch (Optional.ofNullable(response.getStatus()).orElse(999)) {
			case 600:
				return null;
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
				refundRequest.setRefundResponseId(Optional.ofNullable(response).map(FptPayRefundResponse::getRefundId).map(String::valueOf).orElseThrow(() -> new RestException(ProviderCode.PROVIDER_RESPONSE_ERROR, "Yêu cầu hoàn tiền đang chờ xử lý, vui lòng thử lại sau.")));
				commandExecutorService.transactional().execute(
						doPersistTransactionRefundRequest(refundRequest)
				);
				break;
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

}
