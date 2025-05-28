package vn.paytech.payment.schedule.risk.napas;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.client.NotificationServiceClient;
import vn.paytech.payment.repository.PaymentRepository;
import vn.paytech.payment.schedule.risk.napas.io.FraudPaymentProjection;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.utils.Utils;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class NapasAmountRiskTask {

	private static final Logger logger = LoggerFactory.getLogger(NapasAmountRiskTask.class);

	protected final PaymentRepository paymentRepository;
	protected final NotificationServiceClient notificationServiceClient;
	protected final CommandExecutorService commandExecutorService;

	@Value("${scheduling.amount-risk.period.interval:1}")
	private long interval;

	@Value("${scheduling.amount-risk.timeUnit:DAYS}")
	private TimeUnit timeUnit;

	@Value("${scheduling.amount-risk.amount:5000000}")
	private long amountMin;
	
	@Value("${scheduling.amount-risk.channels:}")
	private String[] channels;

	@Value("${scheduling.amount-risk.general-warn:false}")
	private boolean generalWarn;

	@Value("${scheduling.amount-risk.warn.botId:0}")
	protected String BOT_ID;

	@Value("${scheduling.amount-risk.warn.chatId:0}")
	protected String CHAT_ID;

	@Value("${scheduling.amount-risk.warn.threadId:0}")
	protected String THREAD_ID;

	protected DateFormat formatter;

	@PostConstruct
	void init() {
		formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
	}

	@Scheduled(cron = "${scheduling.amount-risk.cron:-}")
	public void doTask() {
		// @formatter:off
		logger.info("[SCHEDULED] Process Check Amount Risk : Period[{} {}]", interval, timeUnit.name());
		Date now = new Date();
		Date fromDate = new Date(now.getTime() - timeUnit.toMillis(interval));
		List<FraudPaymentProjection> payments = paymentRepository.findFraudAmountPayments(amountMin, Arrays.asList(channels), fromDate);
		
		if(payments.isEmpty()) {
			return;
		}

		StringBuilder sb = new StringBuilder();
		sb.append(String.format("*CẢNH BÁO GIAO DỊCH THANH TOÁN TRÊN %s*\n", Utils.VND(amountMin)));
		sb.append("```\n");
		sb.append(String.format("%s | %s | %s | %s | %s | %s | %s\n", getAlignedString("GIAO DỊCH", 15), getAlignedString("ĐƠN HÀNG", 15), getAlignedString("SỐ TIỀN", 10), getAlignedString("PHƯƠNG THỨC THANH TOÁN", 22), getAlignedString("MÃ KHÁCH HÀNG", 15), getAlignedString("KÊNH", 12), getAlignedString("THỜI GIAN", 15)));
		sb.append("------------------------------------------------------------------------------------------------------------------------------\n");
		for (FraudPaymentProjection payment : payments) {
			String content = String.format("%s | %s | %s | %s | %s | %s | %s\n", getAlignedString(payment.getId(), 15), getAlignedString(payment.getOrderId(), 15), getAlignedString(Utils.vnd(payment.getAmount()), 10), getAlignedString(payment.getMethod(), 22), getAlignedString(payment.getPayerId(), 15), getAlignedString(payment.getChannel(), 12), getAlignedString(formatter.format(payment.getUpdateDate()), 15));
			if(sb.length() + content.length() > 4000) {
				sb.append("...");
				break;
			}
			sb.append(content);
		}
		sb.append("```");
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
