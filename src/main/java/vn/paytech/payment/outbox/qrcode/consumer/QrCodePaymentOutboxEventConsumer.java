package vn.paytech.payment.outbox.qrcode.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.entity.QrCodePaymentOutboxEvent;
import vn.paytech.payment.outbox.qrcode.QrCodePaymentOutboxData;
import vn.paytech.payment.service.facade.payment.qr.execute.QrCodePaymentExecutor;

@ConditionalOnProperty(value = "outbox.qrcode.enable", havingValue = "true")
@Component
public class QrCodePaymentOutboxEventConsumer {

	private static final Logger logger = LoggerFactory.getLogger(QrCodePaymentOutboxEventConsumer.class);

	@Autowired
	private QrCodePaymentExecutor executor;

	@Autowired
	private ObjectMapper mapper;

	// @formatter:off
	@RetryableTopic(
			attempts = "${outbox.qrcode.consumer.attempts:3}", 
			backoff = @Backoff(
					delayExpression = "${outbox.qrcode.consumer.backoff.delay:60000}",
					multiplierExpression = "${outbox.qrcode.consumer.backoff.multiplier:0}"
			),
			autoCreateTopics = "${outbox.qrcode.consumer.autoCreateTopics:false}", 
			topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
	)
	@KafkaListener(topics = "${outbox.qrcode.consumer.topic}", concurrency = "3")
	public void consumer(QrCodePaymentOutboxEvent event, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) throws Exception {
		logger.info("[QRCODE EVENT CONSUMER] : Topic[{}] - Original Trace[{}] - Payment[{}]", topic, event.getTraceId(), event.getData());
		executor.execute(mapper.readValue(event.getData(), QrCodePaymentOutboxData.class));
		ack.acknowledge();
	}
	// @formatter:on

	// @formatter:off
	@DltHandler
	public void dlt(QrCodePaymentOutboxEvent in, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) {
		logger.info("[QRCODE EVENT DLT] {} : {}", topic, in);
		ack.acknowledge();
	}
	// @formatter:on

}
