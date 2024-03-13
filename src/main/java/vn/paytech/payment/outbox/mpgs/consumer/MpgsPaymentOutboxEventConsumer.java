package vn.paytech.payment.outbox.mpgs.consumer;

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

import vn.paytech.payment.entity.MpgsPaymentOutboxEvent;
import vn.paytech.payment.outbox.mpgs.MpgsPaymentOutboxData;
import vn.paytech.payment.service.facade.payment.mpgs.MpgsPaymentManager;

@ConditionalOnProperty(value = "outbox.mpgs.enable", havingValue = "true")
@Component
public class MpgsPaymentOutboxEventConsumer {

	private static final Logger logger = LoggerFactory.getLogger(MpgsPaymentOutboxEventConsumer.class);

	@Autowired
	private MpgsPaymentManager mpgsFacade;
	
	@Autowired
	private ObjectMapper mapper;

	// @formatter:off
	@RetryableTopic(
			attempts = "${outbox.mpgs.consumer.attempts:3}", 
			backoff = @Backoff(
					delayExpression = "${outbox.mpgs.consumer.backoff.delay:60000}",
					multiplierExpression = "${outbox.mpgs.consumer.backoff.multiplier:0}"
			),
			autoCreateTopics = "${outbox.mpgs.consumer.autoCreateTopics:false}", 
			topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
	)
	@KafkaListener(topics = "${outbox.mpgs.consumer.topic}", concurrency = "3")
	public void consumer(MpgsPaymentOutboxEvent event, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) throws Exception {
		logger.info("[MPGS CONSUMER] : Topic[{}] - Original Trace[{}] - Payment[{}]", topic, event.getTraceId(), event.getData());
		mpgsFacade.inquiry(mapper.readValue(event.getData(), MpgsPaymentOutboxData.class));
		ack.acknowledge();
	}
	// @formatter:on

	// @formatter:off
	@DltHandler
	public void dlt(MpgsPaymentOutboxEvent in, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) {
		logger.info("[MPGS DLT] "+ in + " from " + topic);
		ack.acknowledge();
	}
	// @formatter:on

}
