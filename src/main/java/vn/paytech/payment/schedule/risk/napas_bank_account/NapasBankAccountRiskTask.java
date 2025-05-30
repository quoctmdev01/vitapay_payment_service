package vn.paytech.payment.schedule.risk.napas_bank_account;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.client.NotificationServiceClient;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.repository.PaymentRepository;
import vn.paytech.payment.schedule.risk.napas.io.FraudPaymentProjection;
import vn.paytech.payment.schedule.risk.napas.io.RiskCardProjection;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.utils.TimeUtils;
import vn.paytech.payment.utils.Utils;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class NapasBankAccountRiskTask {

	private static final Logger logger = LoggerFactory.getLogger(NapasBankAccountRiskTask.class);

	protected final PaymentRepository paymentRepository;
	protected final NotificationServiceClient notificationServiceClient;
	protected final CommandExecutorService commandExecutorService;
	protected final RedisTemplate<String, String> redisTemplate;

	@Value("${scheduling.napas-bank-account-risk.period.interval:3}")
	private long interval;

	@Value("${scheduling.napas-bank-account-risk.timeUnit:DAYS}")
	private TimeUnit timeUnit;

	@Value("${scheduling.napas-bank-account-risk.count:2}")
	private int countMin;

	@Value("${scheduling.napas-bank-account-risk.amount:2000}")
	private long amountMin;

	@Value("${scheduling.napas-bank-account-risk.general-warn:false}")
	private boolean generalWarn;

	@Value("${scheduling.napas-bank-account-risk.warn.botId:0}")
	protected String BOT_ID;

	@Value("${scheduling.napas-bank-account-risk.warn.chatId:0}")
	protected String CHAT_ID;

	@Value("${scheduling.napas-bank-account-risk.warn.threadId:0}")
	protected String THREAD_ID;

	@Value("${scheduling.napas-bank-account-risk.rewarn.interval:3}")
	private long rewarnInterval;

	@Value("${scheduling.napas-bank-account-risk.rewarn.timeUnit:DAYS}")
	private TimeUnit rewarnTimeUnit;

	protected DateFormat formatter;

	@PostConstruct
	void init() {
		formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
	}

	@Scheduled(cron = "${scheduling.napas-card-risk.cron:-}")
	public void doTask() {
		// @formatter:off
		logger.info("[SCHEDULED] Process Check Napas Bank Account Risk : Period[{} {}]", interval, timeUnit.name());
		Date now = new Date();
		Date fromDate = new Date(now.getTime() - timeUnit.toMillis(interval));

		List<RiskCardProjection> cards = paymentRepository.findRiskBankAccounts(countMin, amountMin, Method.DOMESTIC_BANK_ACCOUNT_NUMBER.name(), fromDate);
		
		if(cards.isEmpty() && (TimeUtils.isExactTime(TimeUtils.floorToQuarter(now), 8, 0) || TimeUtils.isExactTime(TimeUtils.floorToQuarter(now), 17, 0))) {
			StringBuilder sb = new StringBuilder();
			sb.append("*CẢNH BÁO TÀI KHOẢN NGÂN HÀNG NỘI ĐỊA DÙNG BỞI NHIỀU KHÁCH HÀNG*\n");
			sb.append("```\n");
			sb.append("No records");
			sb.append("```");
			commandExecutorService.transactional().execute(
				Commands.withName("Send Telegram Message")
					.command(() -> {
						notificationServiceClient.sendTelegramMessage(BOT_ID, CHAT_ID, THREAD_ID, sb.toString());
						return null;
					})
			);
			return;
		}
		
		if(generalWarn) {
			StringBuilder sb = new StringBuilder();
			sb.append("*CẢNH BÁO TÀI KHOẢN NGÂN HÀNG NỘI ĐỊA DÙNG BỞI NHIỀU KHÁCH HÀNG*\n");
			sb.append("```\n");
			sb.append(String.format("%s | %s | %s \n", getAlignedString("SỐ TÀI KHOẢN", 19), getAlignedString("TÊN TÀI KHOẢN", 22), "SỐ KHÁCH HÀNG"));
			sb.append(String.format("---------------------------------------------------------------\n"));
			for (RiskCardProjection card : cards) {
				sb.append(String.format("%s | %s | %s \n", getAlignedString(card.getNumber(), 19), getAlignedString(card.getName(), 22), card.getCount()));
			}
			sb.append("```");
			commandExecutorService.transactional().execute(
				Commands.withName("Send Telegram Message")
					.command(() -> {
						notificationServiceClient.sendTelegramMessage(BOT_ID, CHAT_ID, THREAD_ID, sb.toString());
						return null;
					})
			);
		}
		
		for (RiskCardProjection card : cards) {
			if(!StringUtils.hasText(card.getNumber()) || !StringUtils.hasLength(card.getName())) {
				continue;
			}
			List<FraudPaymentProjection> payments = paymentRepository.findFraudPayments(card.getNumber(), card.getName(), Method.DOMESTIC_BANK_ACCOUNT_NUMBER.name(), fromDate);
			if(payments.isEmpty()) {
				return;
			}
			Collections.sort(payments, (p1, p2) -> p1.getUpdateDate().compareTo(p2.getUpdateDate()));
			StringBuilder sb = new StringBuilder();
			sb.append("*CẢNH BÁO TÀI KHOẢN NGÂN HÀNG NỘI ĐỊA DÙNG BỞI NHIỀU KHÁCH HÀNG*\n");
			sb.append(String.format("%s : *%s*\n", "SỐ TÀI KHOẢN", card.getNumber()));
			sb.append(String.format("%s : *%s*\n", "TÊN TÀI KHOẢN", card.getName()));
			sb.append("```\n");
			sb.append(String.format("%s | %s | %s | %s | %s | %s\n", getAlignedString("GIAO DỊCH", 15), getAlignedString("ĐƠN HÀNG", 15), getAlignedString("SỐ TIỀN", 10), getAlignedString("MÃ KHÁCH HÀNG", 15), getAlignedString("KÊNH", 12), getAlignedString("THỜI GIAN", 15)));
			sb.append("-----------------------------------------------------------------------------------------------------------------\n");
			for (FraudPaymentProjection payment : payments) {
				String content = String.format("%s | %s | %s | %s | %s | %s\n", getAlignedString(payment.getId(), 15), getAlignedString(payment.getOrderId(), 15), getAlignedString(Utils.vnd(payment.getAmount()), 10), getAlignedString(payment.getPayerId(), 15), getAlignedString(payment.getChannel(), 12), getAlignedString(formatter.format(payment.getUpdateDate()), 15));
				if(sb.length() + content.length() > 4000) {
					sb.append("...");
					break;
				}
				sb.append(content);
			}
			sb.append("```");
			
			if(isCached(getCacheKey(card.getNumber() + "-" + card.getName()), sb.toString())) {
				continue;
			}
			
			commandExecutorService.execute(
				Commands.withName("Send Telegram Message")
					.command(() -> {
						notificationServiceClient.sendTelegramMessage(BOT_ID, CHAT_ID, THREAD_ID, sb.toString());
						return null;
					})
			);
			cache(getCacheKey(card.getNumber() + "-" + card.getName()), sb.toString());
		}
		// @formatter:on
	}

	protected void cache(String key, String value) {
		redisTemplate.opsForValue().set(key, value, rewarnInterval, rewarnTimeUnit);
	}

	protected boolean isCached(String key, String value) {
		return Optional.ofNullable(key).map(redisTemplate.opsForValue()::get).map(value::equals).orElse(false);
	}

	protected String getCacheKey(String id) {
		return "napas-account-risk-" + id;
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
