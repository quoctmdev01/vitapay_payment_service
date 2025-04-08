package vn.paytech.payment.outbox.mpgs.producer;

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

import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.entity.MpgsPaymentOutboxEvent;
import vn.paytech.payment.outbox.OutboxEventProjection;
import vn.paytech.payment.service.MpgsPaymentOutboxEventService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.facade.payment.mpgs.execute.MpgsPaymentExecutor;

@ConditionalOnProperty(value = "outbox.mpgs.enable", havingValue = "true")
@Component
@Configuration
public class MpgsPaymentOutboxEventProducer {

	private static final Logger logger = LoggerFactory.getLogger(MpgsPaymentOutboxEventProducer.class);

	@Autowired
	private MpgsPaymentOutboxEventService mpgsPaymentOutboxEventService;

	@Autowired
	private MpgsPaymentExecutor mpgsPaymentExecutor;

	@Autowired
	private CommandExecutorService commandExecutorService;

	@Autowired
	private KafkaTemplate<String, MpgsPaymentOutboxEvent> kafkaTemplate;

	@Value("${outbox.mpgs.consumer.topic}")
	private String mpgsPaymentOutboxEventTopic;

	@Value("${outbox.mpgs.producer.maxReload:5}")
	private int mpgsPaymentOutboxEventMaxReload;

	@Value("${outbox.mpgs.producer.lastUpdatedTime.period:180000}")
	private long mpgsPaymentOutboxEventPeriod;

	// @formatter:off
	@Scheduled(cron = "${outbox.mpgs.producer.cron:-}")
	public void doPublishEvents() throws Exception {
		List<OutboxEventProjection> outboxEvents = mpgsPaymentOutboxEventService.findOutboxEventProjection(null, OutboxEventStatus.PENDING, mpgsPaymentOutboxEventMaxReload, new Date(new Date().getTime() - mpgsPaymentOutboxEventPeriod));
		for (OutboxEventProjection outboxEvent : outboxEvents) {
			publishEvent(getMpgsPaymentOutboxEvent(outboxEvent));
		}
	}
	// @formatter:on

	@Async
	public void publishEvent(MpgsPaymentOutboxEvent outboxEvent) throws Exception {
		logger.info("[MPGS PRODUCER] : MpgsPaymentOutboxEvent[{}] - Original Trace[{}] - Payment[{}] - Reload[{}]",
				outboxEvent.getId(), outboxEvent.getTraceId(), outboxEvent.getData(), outboxEvent.getReload());
		// @formatter:off
		commandExecutorService.transactional().execute(
				mpgsPaymentExecutor.doUpdateMpgsPaymentOutboxEvent(outboxEvent, OutboxEventStatus.APPROVED),
				Commands.withName("Publish MpgsPaymentOutboxEvent[" + outboxEvent.getId() + "] to Topic[" + mpgsPaymentOutboxEventTopic + "]").command(() -> {
					kafkaTemplate.send(mpgsPaymentOutboxEventTopic, outboxEvent);
					return null;
				})
		);
		// @formatter:on
	}

	private MpgsPaymentOutboxEvent getMpgsPaymentOutboxEvent(OutboxEventProjection projection) {
		return new MpgsPaymentOutboxEvent(projection.getId(), projection.getTraceId(), projection.getStatus(),
				projection.getData(), projection.getReload(), projection.getCreatedTime(), projection.getUpdatedTime());
	}

}
