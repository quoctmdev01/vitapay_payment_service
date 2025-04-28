package vn.paytech.payment.schedule.refund.retrieve;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.client.NotificationServiceClient;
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
import vn.paytech.payment.utils.Utils;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class RefundRetrieveSchedule {

	private static final Logger logger = LoggerFactory.getLogger(RefundRetrieveSchedule.class);

	protected final PaymentProcessManager paymentProcessManager;
	protected final TransactionRefundRequestRepository refundRequestRepository;
	protected final NotificationServiceClient notificationServiceClient;
	protected final CommandExecutorService commandExecutorService;
	protected final RefundFacade refundFacade;

	@Value("${scheduling.refund-retrieve.max-attempt:5}")
	private int maxAttempt;
	
	@Value("${scheduling.refund-retrieve.warn.botId:0}")
	protected String BOT_ID;

	@Value("${scheduling.refund-retrieve.warn.chatId:0}")
	protected String CHAT_ID;

	@Value("${scheduling.refund-retrieve.warn.threadId:0}")
	protected String THREAD_ID;
	
	@Value("${scheduling.refund-retrieve.warn.warnCount:10}")
	protected int WARN_COUNT;

	@Scheduled(cron = "${scheduling.refund-retrieve.cron:-}")
	public void apply() {
		// @formatter:off
		logger.info("[SCHEDULED] Refund Retrieve : Max Attempt[{}]", maxAttempt);
		List<TransactionRefundRequest> datas = refundRequestRepository.findRetryable(TransactionRefundStatus.PENDING, new Date());
		List<TransactionRefundRequest> pendingList = new ArrayList<>();
		for (TransactionRefundRequest data : datas) {
			if(data.getReloadCount() >= maxAttempt) {
				pendingList.add(data);
				continue;
			}
			try {
				commandExecutorService.transactional().execute(doUpdateReload(data, new Date()));
				refundFacade.retrieveRefundTransaction(data.getId());
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
			}
		}
		if(!pendingList.isEmpty() && LocalDateTime.now().getMinute() % WARN_COUNT == 0) {
			warn(datas);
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

	protected void warn(List<TransactionRefundRequest> datas) {
		// @formatter:off
		StringBuilder sb = new StringBuilder();
		sb.append("🗿🗿🗿 *GIAO DỊCH HOÀN TIỀN CHƯA ĐƯỢC XỬ LÝ* 🗿🗿🗿\n");
		sb.append("```\n");
		for (TransactionRefundRequest data : datas) {
			String row = String.format("%s| %s| %s| %s| %s\n", 
					getAlignedString(data.getTransactionId(), 18),
					getAlignedString(data.getChannel(), 12),
					getAlignedString(data.getMethod(), 18),
					getAlignedString(Utils.VND(data.getAmount()), 10),
					data.getStatus().name());
			sb.append(row);
		}
		sb.append("```\n");
		commandExecutorService.execute(
			Commands.withName("Send Telegram Message")
				.command(() -> {
					notificationServiceClient.sendTelegramMessage(BOT_ID, CHAT_ID, THREAD_ID, sb.toString());
				return null;
			})
		);
		// @formatter:on
	}
	
	protected String getAlignedString(String text, int size) {
		if (StringUtils.hasText(text)) {
			text = text.trim();
			if (text.length() >= size) {
				return text;
			}
			return text.concat(new String(new char[size - text.length()]));
		}
		return new String(new char[size]);
	}
	
}
