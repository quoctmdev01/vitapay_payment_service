package vn.paytech.payment.schedule;

import java.util.Date;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class OrderTimeoutSchedule {

	private static final Logger logger = LoggerFactory.getLogger(OrderTimeoutSchedule.class);

	protected final OrderService orderService;
	protected final CommandExecutorService commandExecutorService;

	@Value("${scheduling.order-timeout.period.duration:1}")
	private long duration;

	@Value("${scheduling.order-timeout.timeUnit:DAYS}")
	private TimeUnit timeUnit;

	@Scheduled(cron = "${scheduling.order-timeout.cron:-}")
	protected void updateOrderTimeout() {
		// @formatter:off
		logger.info("[SCHEDULED] Process Order Timeout : Period[{} {}]", duration, timeUnit.name());
		Date now = new Date();
		Date fromDate = new Date(now.getTime() - timeUnit.toMillis(duration));

		commandExecutorService.transactional().execute(
			Commands.withName("Update Order Timeout From[" + fromDate + "]")
				.command(() -> {
					int result = orderService.updateOrderTimeout(fromDate, OrderStatus.TIMEOUT, OrderStatus.CREATED, now);
					logger.info("[TIMEOUT] Order Status Updated : {}", result);
					return null;
				})
		);
		// @formatter:on
	}

}
