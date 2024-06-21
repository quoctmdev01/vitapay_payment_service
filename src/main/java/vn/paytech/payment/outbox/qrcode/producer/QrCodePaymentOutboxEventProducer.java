package vn.paytech.payment.outbox.qrcode.producer;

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
import vn.paytech.payment.entity.QrCodePaymentOutboxEvent;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.outbox.OutboxEventProjection;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.QrCodePaymentOutboxEventService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;

@ConditionalOnProperty(value = "outbox.qrcode.enable", havingValue = "true")
@Component
@Configuration
public class QrCodePaymentOutboxEventProducer {

	private static final Logger logger = LoggerFactory.getLogger(QrCodePaymentOutboxEventProducer.class);

	@Autowired
	private QrCodePaymentOutboxEventService outboxEventService;

	@Autowired
	private CommandExecutorService commandExecutorService;

	@Autowired
	private KafkaTemplate<String, QrCodePaymentOutboxEvent> kafkaTemplate;

	@Value("${outbox.qrcode.consumer.topic}")
	private String outboxEventTopic;

	@Value("${outbox.qrcode.producer.maxReload:5}")
	private int outboxEventMaxReload;

	@Value("${outbox.qrcode.producer.lastUpdatedTime.period:180000}")
	private long outboxEventPeriod;

	// @formatter:off
	@Scheduled(cron = "${outbox.qrcode.producer.cron:-}")
//	@Scheduled(initialDelay = 10000, fixedDelay = Long.MAX_VALUE)
	public void doPublishEvents() throws Exception {
		List<OutboxEventProjection> outboxEvents = outboxEventService.findOutboxEventProjection(null, OutboxEventStatus.PENDING, outboxEventMaxReload, new Date(new Date().getTime() - outboxEventPeriod));
		for (OutboxEventProjection outboxEvent : outboxEvents) {
			publishEvent(getOutboxEvent(outboxEvent));
		}
	}
	// @formatter:on

	@Async
	public void publishEvent(QrCodePaymentOutboxEvent outboxEvent) throws Exception {
		logger.info(
				"[QRCODE PAYMENT EVENT PRODUCER] : QrCodePaymentOutboxEvent[{}] - Original Trace[{}] - Payment[{}] - Reload[{}]",
				outboxEvent.getId(), outboxEvent.getTraceId(), outboxEvent.getData(), outboxEvent.getReload());
		// @formatter:off
		commandExecutorService.transactionalExecute(
				doUpdateOutboxEventStatus(outboxEvent, OutboxEventStatus.APPROVED),
				Command.withName("Publish ZaloPayPaymentOutboxEvent[" + outboxEvent.getId() + "] to Topic[" + outboxEventTopic + "]").command(() -> {
					kafkaTemplate.send(outboxEventTopic, outboxEvent);
					return null;
				})
		);
		// @formatter:on
	}

	private QrCodePaymentOutboxEvent getOutboxEvent(OutboxEventProjection projection) {
		return new QrCodePaymentOutboxEvent(projection.getId(), projection.getTraceId(), projection.getStatus(),
				projection.getData(), projection.getReload(), projection.getCreatedTime(), projection.getUpdatedTime());
	}

	public NamedCommand<Void> doUpdateOutboxEventStatus(QrCodePaymentOutboxEvent outboxEvent,
			OutboxEventStatus status) {
		// @formatter:off
		return Command.withName("Update QrCodePaymentOutboxEvent[" + outboxEvent.getId() + "] status -> " + status).command(() -> {
			outboxEvent.setUpdatedTime(new Date());
			if (outboxEventService.updateOutboxEventStatus(outboxEvent.getId(), status, outboxEvent.getStatus(), outboxEvent.getUpdatedTime()) != 1) {
				logger.error("Update QrCodePaymentOutboxEvent[{}] status failed. Current Status : {}, Incoming Status : {}", outboxEvent.getId(), outboxEvent.getStatus(), status.name());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Cập nhật trạng thái QrCodePaymentOutboxEvent thất bại.");
			}
			outboxEvent.setStatus(status);
			return null;
		});
		// @formatter:on
	}

}
