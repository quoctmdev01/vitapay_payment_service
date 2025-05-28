package vn.paytech.payment.outbox.refund.producer;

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
import vn.paytech.payment.entity.RetrieveRefundOutboxEvent;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.outbox.OutboxEventProjection;
import vn.paytech.payment.service.RetrieveRefundOutboxEventService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;

@ConditionalOnProperty(value = "outbox.refund.enable", havingValue = "true")
@Component
@Configuration
public class RetrieveRefundOutboxEventProducer {

	private static final Logger logger = LoggerFactory.getLogger(RetrieveRefundOutboxEventProducer.class);

	@Autowired
	private RetrieveRefundOutboxEventService outboxEventService;

	@Autowired
	private CommandExecutorService commandExecutorService;

	@Autowired
	private KafkaTemplate<String, RetrieveRefundOutboxEvent> kafkaTemplate;

	@Value("${outbox.refund.consumer.topic}")
	private String outboxEventTopic;

	@Value("${outbox.refund.producer.maxReload:5}")
	private int outboxEventMaxReload;

	@Value("${outbox.refund.producer.lastUpdatedTime.period:180000}")
	private long outboxEventPeriod;

	// @formatter:off
	@Scheduled(cron = "${outbox.refund.producer.cron:-}")
//	@Scheduled(initialDelay = 10000, fixedDelay = Long.MAX_VALUE)
	public void doPublishEvents() throws Exception {
		List<OutboxEventProjection> outboxEvents = outboxEventService.findOutboxEventProjection(null, OutboxEventStatus.PENDING, outboxEventMaxReload, new Date(new Date().getTime() - outboxEventPeriod));
		for (OutboxEventProjection outboxEvent : outboxEvents) {
			publishEvent(getOutboxEvent(outboxEvent));
		}
	}
	// @formatter:on

	@Async
	public void publishEvent(RetrieveRefundOutboxEvent outboxEvent) throws Exception {
		// @formatter:off
		logger.info("[RETRIEVE REFUND EVENT PRODUCER] : RetrieveRefundOutboxEvent[{}] - Original Trace[{}] - Payment[{}] - Reload[{}]", outboxEvent.getId(), outboxEvent.getTraceId(), outboxEvent.getData(), outboxEvent.getReload());
		commandExecutorService.transactional().execute(
				doUpdateOutboxEventStatus(outboxEvent, OutboxEventStatus.APPROVED),
				Commands.withName("Publish ZaloPayPaymentOutboxEvent[" + outboxEvent.getId() + "] to Topic[" + outboxEventTopic + "]").command(() -> {
					kafkaTemplate.send(outboxEventTopic, outboxEvent);
					return null;
				})
		);
		// @formatter:on
	}

	private RetrieveRefundOutboxEvent getOutboxEvent(OutboxEventProjection projection) {
		return new RetrieveRefundOutboxEvent(projection.getId(), projection.getTraceId(), projection.getStatus(),
				projection.getData(), projection.getReload(), projection.getCreatedTime(), projection.getUpdatedTime());
	}

	public NamedCommand<Void> doUpdateOutboxEventStatus(RetrieveRefundOutboxEvent outboxEvent,
			OutboxEventStatus status) {
		// @formatter:off
		return Commands.withName("Update RetrieveRefundOutboxEvent[" + outboxEvent.getId() + "] status -> " + status).command(() -> {
			outboxEvent.setUpdatedTime(new Date());
			if (outboxEventService.updateOutboxEventStatus(outboxEvent.getId(), status, outboxEvent.getStatus(), outboxEvent.getUpdatedTime()) != 1) {
				logger.error("Update RetrieveRefundOutboxEvent[{}] status failed. Current Status : {}, Incoming Status : {}", outboxEvent.getId(), outboxEvent.getStatus(), status.name());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Cập nhật trạng thái RetrieveRefundOutboxEvent thất bại.");
			}
			outboxEvent.setStatus(status);
			return null;
		});
		// @formatter:on
	}

}
