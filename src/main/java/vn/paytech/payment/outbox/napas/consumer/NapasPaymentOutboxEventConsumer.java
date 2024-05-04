package vn.paytech.payment.outbox.napas.consumer;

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
import vn.paytech.payment.outbox.napas.NapasPaymentOutboxData;
import vn.paytech.payment.service.facade.payment.napas.NapasPaymentManager;

@ConditionalOnProperty(value = "outbox.napas.enable", havingValue = "true")
@Component
public class NapasPaymentOutboxEventConsumer {

	private static final Logger logger = LoggerFactory.getLogger(NapasPaymentOutboxEventConsumer.class);

	@Autowired
	private NapasPaymentManager napasPaymentFacade;

	@Autowired
	private ObjectMapper mapper;

	// @formatter:off
	@RetryableTopic(
			attempts = "${outbox.napas.consumer.attempts:3}", 
			backoff = @Backoff(
					delayExpression = "${outbox.napas.consumer.backoff.delay:60000}",
					multiplierExpression = "${outbox.napas.consumer.backoff.multiplier:0}"
			),
			autoCreateTopics = "${outbox.napas.consumer.autoCreateTopics:false}", 
			topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
	)
	@KafkaListener(topics = "${outbox.napas.consumer.topic}", concurrency = "3")
	public void consumer(NapasPaymentOutboxEvent event, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) throws Exception {
		logger.info("[NAPAS PAYMENT INQUIRY CONSUMER] : Topic[{}] - Original Trace[{}] - Payment[{}]", topic, event.getTraceId(), event.getData());
		napasPaymentFacade.inquiryNapasPayment(mapper.readValue(event.getData(), NapasPaymentOutboxData.class));
		ack.acknowledge();
	}
	// @formatter:on

	// @formatter:off
	@DltHandler
	public void dlt(NapasPaymentOutboxEvent in, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) {
		logger.info("[NAPAS INQUIRY DLT] "+ in + " from " + topic);
		ack.acknowledge();
	}
	// @formatter:on

}
