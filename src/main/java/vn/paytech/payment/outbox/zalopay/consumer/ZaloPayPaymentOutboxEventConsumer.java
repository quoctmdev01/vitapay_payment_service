package vn.paytech.payment.outbox.zalopay.consumer;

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

import vn.paytech.payment.entity.NapasPaymentOutboxEvent;
import vn.paytech.payment.entity.ZaloPayPaymentOutboxEvent;
import vn.paytech.payment.outbox.zalopay.ZaloPayPaymentOutboxData;
import vn.paytech.payment.service.facade.payment.zalopay.ZaloPayPaymentManager;

@ConditionalOnProperty(value = "outbox.zalopay.enable", havingValue = "true")
@Component
public class ZaloPayPaymentOutboxEventConsumer {

	private static final Logger logger = LoggerFactory.getLogger(ZaloPayPaymentOutboxEventConsumer.class);

	@Autowired
	private ZaloPayPaymentManager zaloPayPaymentManager;

	@Autowired
	private ObjectMapper mapper;

	// @formatter:off
	@RetryableTopic(
			attempts = "${outbox.zalopay.consumer.attempts:3}", 
			backoff = @Backoff(
					delayExpression = "${outbox.zalopay.consumer.backoff.delay:60000}",
					multiplierExpression = "${outbox.zalopay.consumer.backoff.multiplier:0}"
			),
			autoCreateTopics = "${outbox.zalopay.consumer.autoCreateTopics:false}", 
			topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
	)
	@KafkaListener(topics = "${outbox.zalopay.consumer.topic}", concurrency = "3")
	public void consumer(ZaloPayPaymentOutboxEvent event, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) throws Exception {
		logger.info("[ZALOPAY RETRIEVE EVENT CONSUMER] : Topic[{}] - Original Trace[{}] - Payment[{}]", topic, event.getTraceId(), event.getData());
		zaloPayPaymentManager.retrieve(mapper.readValue(event.getData(), ZaloPayPaymentOutboxData.class));
		ack.acknowledge();
	}
	// @formatter:on

	// @formatter:off
	@DltHandler
	public void dlt(NapasPaymentOutboxEvent in, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) {
		logger.info("[ZALOPAY RETRIEVE EVENT DLT] {} : {}", topic, in);
		ack.acknowledge();
	}
	// @formatter:on

}
