package vn.paytech.payment.outbox.zalopay.producer;

import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.entity.ZaloPayPaymentOutboxEvent;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.outbox.OutboxEventProjection;
import vn.paytech.payment.service.ZaloPayPaymentOutboxEventService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;

@ConditionalOnProperty(value = "outbox.zalopay.enable", havingValue = "true")
@Component
@Configuration
public class ZaloPayPaymentOutboxEventProducer {

	private static final Logger logger = LoggerFactory.getLogger(ZaloPayPaymentOutboxEventProducer.class);

	@Autowired
	private ZaloPayPaymentOutboxEventService zaloPayPaymentOutboxEventService;

	@Autowired
	private CommandExecutorService commandExecutorService;

	@Autowired
	private KafkaTemplate<String, ZaloPayPaymentOutboxEvent> kafkaTemplate;

	@Value("${outbox.zalopay.consumer.topic}")
	private String outboxEventTopic;

	@Value("${outbox.zalopay.producer.maxReload:5}")
	private int outboxEventMaxReload;

	@Value("${zalopay.order.create.expireTime:900}")
	private long EXPIRE_DURATION_SECONDS;

	// @formatter:off
	@Scheduled(cron = "${outbox.zalopay.producer.cron:-}")
//	@Scheduled(initialDelay = 10000, fixedDelay = Long.MAX_VALUE)
	public void doPublishEvents() throws Exception {
		List<OutboxEventProjection> outboxEvents = zaloPayPaymentOutboxEventService.findOutboxEventProjection(null, OutboxEventStatus.PENDING, outboxEventMaxReload, new Date(new Date().getTime() - getOutboxEventPeriod()));
		for (OutboxEventProjection outboxEvent : outboxEvents) {
			publishEvent(getOutboxEvent(outboxEvent));
		}
	}
	// @formatter:on

	@Async
	public void publishEvent(ZaloPayPaymentOutboxEvent outboxEvent) throws Exception {
		logger.info(
				"[ZALOPAY RETRIEVE EVENT PRODUCER] : ZaloPayPaymentOutboxEvent[{}] - Original Trace[{}] - Payment[{}] - Reload[{}]",
				outboxEvent.getId(), outboxEvent.getTraceId(), outboxEvent.getData(), outboxEvent.getReload());
		// @formatter:off
		commandExecutorService.transactional().execute(
				doUpdateOutboxEventStatus(outboxEvent, OutboxEventStatus.APPROVED),
				Commands.withName("Publish ZaloPayPaymentOutboxEvent[" + outboxEvent.getId() + "] to Topic[" + outboxEventTopic + "]").command(() -> {
					kafkaTemplate.send(outboxEventTopic, outboxEvent);
					return null;
				})
		);
		// @formatter:on
	}

	protected long getOutboxEventPeriod() {
		return EXPIRE_DURATION_SECONDS * 1000 + 60000;
	}

	private ZaloPayPaymentOutboxEvent getOutboxEvent(OutboxEventProjection projection) {
		return new ZaloPayPaymentOutboxEvent(projection.getId(), projection.getTraceId(), projection.getStatus(),
				projection.getData(), projection.getReload(), projection.getCreatedTime(), projection.getUpdatedTime());
	}

	public NamedCommand<Void> doUpdateOutboxEventStatus(ZaloPayPaymentOutboxEvent outboxEvent,
			OutboxEventStatus status) {
		// @formatter:off
		return Commands.withName("Update ZaloPayPaymentOutboxEvent[" + outboxEvent.getId() + "] status -> " + status).command(() -> {
			outboxEvent.setUpdatedTime(new Date());
			if (zaloPayPaymentOutboxEventService.updateOutboxEventStatus(outboxEvent.getId(), status, outboxEvent.getStatus(), outboxEvent.getUpdatedTime()) != 1) {
				logger.error("Update ZaloPayPaymentOutboxEvent[{}] status failed. Current Status : {}, Incoming Status : {}", outboxEvent.getId(), outboxEvent.getStatus(), status.name());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Cập nhật trạng thái ZaloPayPaymentOutboxEvent thất bại.");
			}
			outboxEvent.setStatus(status);
			return null;
		});
		// @formatter:on
	}

}
