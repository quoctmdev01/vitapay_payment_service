package vn.paytech.payment.service.facade.refund.executor;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.payment.zalopay.connect.ZaloPayConnect;
import vn.paytech.payment.service.facade.payment.zalopay.connect.io.ZaloPayRefundResponse;

@Component
public class ZaloPayRefundExecutor extends DefaultRefundExecutor {

	private static final Logger logger = LoggerFactory.getLogger(DefaultRefundExecutor.class);

	@Autowired
	protected ZaloPayConnect zaloPayConnect;

	@Autowired
	protected PaymentService paymentService;

	@Value("${outbox.refund.retrieve.zalopay.enable:false}")
	protected boolean enableAutoRetrieve;

	@Value("${outbox.refund.enable:false}")
	protected boolean enableOutboxRefundRetrieve;

	@Override
	protected NamedCommand<Void> doCancelWithBank(TransactionRefundRequest refundRequest) {
		// @formatter:off
		return Commands.withName("[ZALOPAY REFUND] Request Refund.").command(() -> {
			ZaloPayRefundResponse refundResponse = null;
			Payment payment = paymentService.findById(refundRequest.getTransactionId());
			long refundAmount = refundRequest.getAmount() + refundRequest.getUserFee();
			try {
				refundResponse = zaloPayConnect.refund(payment, refundRequest.getRefundRequestId(), refundAmount);
			} catch (RestException e) {
				logger.error(e.getMessage(), e);
				throw e;
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
			refundRequest.setRefundResponseId(Optional.ofNullable(refundResponse).map(ZaloPayRefundResponse::getRefundId).map(String::valueOf).orElseThrow(() -> new RestException(ProviderCode.PROVIDER_RESPONSE_ERROR, "Yêu cầu hoàn tiền đang chờ xử lý, vui lòng thử lại sau.")));
			commandExecutorService.transactional().execute(
					doPersistTransactionRefundRequest(refundRequest)
			);
			return null;
		});
		// @formatter:on
	}

	@Override
	protected NamedCommand<Void> doRetrieveCancelResultWithBank(TransactionRefundRequest refundRequest) {
		// @formatter:off
		return Commands.withName("[ZALOPAY RETRIEVE REFUND] Retrieve Refund.").command(() -> {
			try {
				zaloPayConnect.retrieveRefund(refundRequest.getRefundRequestId());
			} catch (RestException e) {
				logger.error(e.getMessage(), e);
				throw e;
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
			return null;
		});
		// @formatter:on
	}

	@Override
	protected String generateRefundRequestId(TransactionRefundRequest refundRequest) {
		return zaloPayConnect.generateRefundRequestId(refundRequest.getId());
	}

	@Override
	protected boolean enableAutoRetrieveRefund() {
		return enableAutoRetrieve && enableOutboxRefundRetrieve;
	}

}