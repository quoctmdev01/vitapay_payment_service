package vn.paytech.payment.outbox.napas.producer;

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
import vn.paytech.payment.entity.NapasPaymentOutboxEvent;
import vn.paytech.payment.outbox.OutboxEventProjection;
import vn.paytech.payment.service.NapasPaymentOutboxEventService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.facade.payment.napas.authorize.NapasPaymentAuthorizer;

@ConditionalOnProperty(value = "outbox.napas.enable", havingValue = "true")
@Component
@Configuration
public class NapasPaymentOutboxEventProducer {

	private static final Logger logger = LoggerFactory.getLogger(NapasPaymentOutboxEventProducer.class);

	@Autowired
	private NapasPaymentOutboxEventService napasOutboxEventService;

	@Autowired
	private NapasPaymentAuthorizer napasPaymentAuthorizer;

	@Autowired
	private CommandExecutorService commandExecutorService;

	@Autowired
	private KafkaTemplate<String, NapasPaymentOutboxEvent> kafkaTemplate;

	@Value("${outbox.napas.consumer.topic}")
	private String napasOutboxEventTopic;

	@Value("${outbox.napas.producer.maxReload:5}")
	private int napasOutboxEventMaxReload;

	@Value("${outbox.napas.producer.lastUpdatedTime.period:180000}")
	private long napasOutboxEventPeriod;

	// @formatter:off
	@Scheduled(cron = "${outbox.napas.producer.cron:-}")
//	@Scheduled(initialDelay = 10000, fixedDelay = Long.MAX_VALUE)
	public void doPublishEvents() throws Exception {
		List<OutboxEventProjection> outboxEvents = napasOutboxEventService.findOutboxEventProjection(null, OutboxEventStatus.PENDING, napasOutboxEventMaxReload, new Date(new Date().getTime() - napasOutboxEventPeriod));
		for (OutboxEventProjection outboxEvent : outboxEvents) {
			publishEvent(getNapasPaymentOutboxEvent(outboxEvent));
		}
	}
	// @formatter:on

	@Async
	public void publishEvent(NapasPaymentOutboxEvent outboxEvent) throws Exception {
		logger.info(
				"[NAPAS PAYMENT INQUIRY PRODUCER] : NapasPaymentOutboxEvent[{}] - Original Trace[{}] - Payment[{}] - Reload[{}]",
				outboxEvent.getId(), outboxEvent.getTraceId(), outboxEvent.getData(), outboxEvent.getReload());
		// @formatter:off
		commandExecutorService.transactional().execute(
				napasPaymentAuthorizer.doUpdateNapasPaymentOutboxEvent(outboxEvent, OutboxEventStatus.APPROVED),
				Commands.withName("Publish NapasPaymentOutboxEvent[" + outboxEvent.getId() + "] to Topic[" + napasOutboxEventTopic + "]").command(() -> {
					kafkaTemplate.send(napasOutboxEventTopic, outboxEvent);
					return null;
				})
		);
		// @formatter:on
	}

	private NapasPaymentOutboxEvent getNapasPaymentOutboxEvent(OutboxEventProjection projection) {
		return new NapasPaymentOutboxEvent(projection.getId(), projection.getTraceId(), projection.getStatus(),
				projection.getData(), projection.getReload(), projection.getCreatedTime(), projection.getUpdatedTime());
	}

}
