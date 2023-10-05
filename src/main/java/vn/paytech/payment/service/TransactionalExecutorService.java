package vn.paytech.payment.service;

import javax.transaction.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;

@Service
public class TransactionalExecutorService {

	private static final Logger logger = LoggerFactory.getLogger(TransactionalExecutorService.class);

	@Transactional
	public void transactionalExecute(Command... commands) throws Exception {
		logger.info("----------START TRANSACTION----------");
		try {
			for (Command command : commands) {
				command.execute();
			}
			logger.info("-----------END TRANSACTION-----------");
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------ROLLBACK TRANSACTION-----------");
			throw e;
		}
	}

	@Transactional
	public void transactionalExecute(NamedCommand... commands) throws Exception {
		logger.info("----------START TRANSACTION----------");
		try {
			for (NamedCommand command : commands) {
				logger.info("[COMMAND] -> {}", command.getName());
				command.execute();
			}
			logger.info("-----------END TRANSACTION-----------");
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------ROLLBACK TRANSACTION-----------");
			throw e;
		}
	}

}
