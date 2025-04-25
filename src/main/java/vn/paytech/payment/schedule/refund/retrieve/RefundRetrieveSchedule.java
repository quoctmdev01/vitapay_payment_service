package vn.paytech.payment.schedule.refund.retrieve;

import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JConstants.TransactionRefundStatus;
import vn.paytech.payment.core.PaymentProcessManager;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.repository.TransactionRefundRequestRepository;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.facade.refund.RefundFacade;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class RefundRetrieveSchedule {

	private static final Logger logger = LoggerFactory.getLogger(RefundRetrieveSchedule.class);

	protected final PaymentProcessManager paymentProcessManager;
	protected final TransactionRefundRequestRepository refundRequestRepository;
	protected final CommandExecutorService commandExecutorService;
	protected final RefundFacade refundFacade;

	@Value("${scheduling.refund-retrieve.max-attempt:5}")
	private int maxAttempt;

	@Scheduled(cron = "${scheduling.refund-retrieve.cron:-}")
	public void apply() {
		// @formatter:off
		logger.info("[SCHEDULED] Refund Retrieve : Max Attempt[{}]", maxAttempt);
		List<TransactionRefundRequest> datas = refundRequestRepository.findRetryable(TransactionRefundStatus.PENDING, new Date(), maxAttempt);
		for (TransactionRefundRequest data : datas) {
			try {
				commandExecutorService.transactional().execute(doUpdateReload(data, new Date()));
				refundFacade.retrieveRefundTransaction(data.getId());
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
			}
		}
		// @formatter:on
	}

	protected NamedCommand<Void> doUpdateReload(TransactionRefundRequest data, Date time) {
		// @formatter:off
		return Commands.withName("Do Update TransactionRefundRequest[" + data.getId() + "] Reload").command(() -> {
			int rs = refundRequestRepository.updateReload(data.getId(), time, data.getReloadCount() + 1, data.getReloadCount());
			if (rs != 1) {
				logger.error("Update TransactionRefundRequest reload failed. Id : {}, Current reload : {}, Incoming reload : {}, Result : {}", data.getId(), data.getReloadCount(), data.getReloadCount() + 1, rs);
				throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED);
			}
			data.setReloadCount(data.getReloadCount() + 1);
			data.setReloadTime(time);
			return null;
		});
		// @formatter:on
	}

}
