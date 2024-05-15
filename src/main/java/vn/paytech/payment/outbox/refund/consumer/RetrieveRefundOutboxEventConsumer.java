package vn.paytech.payment.outbox.refund.consumer;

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

import vn.paytech.payment.entity.RetrieveRefundOutboxEvent;
import vn.paytech.payment.entity.ZaloPayPaymentOutboxEvent;
import vn.paytech.payment.outbox.refund.RetrieveRefundOutboxData;
import vn.paytech.payment.service.facade.refund.RefundFacade;

@ConditionalOnProperty(value = "outbox.refund.enable", havingValue = "true")
@Component
public class RetrieveRefundOutboxEventConsumer {

	private static final Logger logger = LoggerFactory.getLogger(RetrieveRefundOutboxEventConsumer.class);

	@Autowired
	private RefundFacade refundFacade;

	@Autowired
	private ObjectMapper mapper;

	// @formatter:off
	@RetryableTopic(
			attempts = "${outbox.refund.consumer.attempts:3}", 
			backoff = @Backoff(
					delayExpression = "${outbox.refund.consumer.backoff.delay:60000}",
					multiplierExpression = "${outbox.refund.consumer.backoff.multiplier:0}"
			),
			autoCreateTopics = "${outbox.refund.consumer.autoCreateTopics:false}", 
			topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
	)
	@KafkaListener(topics = "${outbox.refund.consumer.topic}", concurrency = "3")
	public void consumer(RetrieveRefundOutboxEvent event, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) throws Exception {
		logger.info("[RETRIEVE REFUND EVENT CONSUMER] : Topic[{}] - Original Trace[{}] - RefundRequest[{}]", topic, event.getTraceId(), event.getData());
		refundFacade.retrieveRefundTransaction(mapper.readValue(event.getData(), RetrieveRefundOutboxData.class));
		ack.acknowledge();
	}
	// @formatter:on

	// @formatter:off
	@DltHandler
	public void dlt(ZaloPayPaymentOutboxEvent in, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic, Acknowledgment ack) {
		logger.info("[ZALOPAY RETRIEVE EVENT DLT] {} : {}", topic, in);
		ack.acknowledge();
	}
	// @formatter:on

}
