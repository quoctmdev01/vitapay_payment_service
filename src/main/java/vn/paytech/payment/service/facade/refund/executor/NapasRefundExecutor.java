package vn.paytech.payment.service.facade.refund.executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.napas.NapasRefundResponse;
import vn.paytech.payment.service.NapasPaymentService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.payment.napas.connect.NapasConnect;

@Service
public class NapasRefundExecutor extends DefaultRefundExecutor {

	private static final Logger logger = LoggerFactory.getLogger(NapasRefundExecutor.class);

	@Autowired
	private NapasConnect napasConnect;

	@Autowired
	private NapasPaymentService napasPaymentService;

	@Override
	protected NamedCommand<Void> doCancelWithBank(TransactionRefundRequest refundRequest) {
		// @formatter:off
		return Commands.withName("[NAPAS REFUND] Request Refund Napas.").command(() -> {
			NapasPayment payment = null; 
			NapasRefundResponse refundResponse = null;
			long refundAmount = refundRequest.getAmount() + refundRequest.getUserFee();
			
			payment = napasPaymentService.findById(refundRequest.getTransactionId()).orElseThrow(() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND, "Không tìm thấy thông tin giao dịch Napas."));
			try {
				refundResponse = napasConnect.refund(payment, refundRequest.getRefundRequestId(), refundAmount);
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
			}
			
			if(refundResponse == null) {
				throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT);
			}
			switch (refundResponse.getResult()) {
			case "SUCCESS":
				if(refundResponse.getTransaction().getAmount().longValue() != refundAmount) {
					logger.error("Nhà cung cấp trả về Amount invalid : {}, Refund Amount : {}", refundResponse.getTransaction().getAmount().longValue(), refundAmount);
					throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT);
				}
				return null;
			case "FAILURE":
				throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT);
			default:
				throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT);
			}
		});
		// @formatter:on
	}

	@Override
	protected NamedCommand<Void> doRetrieveCancelResultWithBank(TransactionRefundRequest refundRequest) {
		throw new RestException(ProviderCode.PROVIDER_PENDING_RESULT);
	}

}
