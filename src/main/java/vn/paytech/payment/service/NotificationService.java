package vn.paytech.payment.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.io.notification.BalanceChangeAction;
import vn.paytech.payment.io.notification.BalanceChangeModel;
import vn.paytech.payment.io.notification.TransactionVO;

@Service
@RequiredArgsConstructor
public class NotificationService {

	private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

	@Autowired
	private KafkaTemplate<String, BalanceChangeModel> kafkaTemplate;

	@Value("${wallet.notification.balanceChange.topic:balanceChangeTopic}")
	private String balanceChangeTopic;

	public void publishBalanceChangeNotify(BalanceChangeAction action, TransactionVO transactionVO, long amount) {
		logger.info("[NOTIFICATION] Sending Kafka message {} for transaction: {}", action, transactionVO);
		BalanceChangeModel change = BalanceChangeModel.builder().action(action).transactionVO(transactionVO)
				.amount(amount).build();
		kafkaTemplate.send(balanceChangeTopic, change);
	}

}
