package vn.paytech.payment.service;

import javax.transaction.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;

@Service
public class CommandExecutorService {

	private static final Logger logger = LoggerFactory.getLogger(CommandExecutorService.class);

	// ----------------------- TRANSACTIONAL -----------------------
	/**
	 * Execute Commands
	 */
	@Transactional
	@Deprecated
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

	/**
	 * Execute NamedCommands, thêm log Command name
	 */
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

	// ----------------------- ASYNCHRONOUS -----------------------
	/**
	 * Async Execute Commands
	 */
	@Async
	@Deprecated
	public void asyncExecute(Command... commands) throws Exception {
		logger.info("----------START ASYNC----------");
		try {
			for (Command command : commands) {
				command.execute();
			}
			logger.info("-----------END ASYNC-----------");
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
	}

	/**
	 * Async Execute NamedCommands, thêm log Command name
	 */
	@Async
	public void asyncExecute(NamedCommand... commands) throws Exception {
		logger.info("----------START ASYNC----------");
		try {
			for (NamedCommand command : commands) {
				logger.info("[ASYNC COMMAND] -> {}", command.getName());
				command.execute();
			}
			logger.info("-----------END ASYNC-----------");
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
	}

	// ----------------------- ASYNCHRONOUS -----------------------
	public void execute(NamedCommand... commands) throws Exception {
		logger.info("----------START EXECUTE----------");
		try {
			for (NamedCommand command : commands) {
				logger.info("[COMMAND] -> {}", command.getName());
				command.execute();
			}
			logger.info("-----------END EXECUTE-----------");
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------FAILED EXECUTE-----------");
			throw e;
		}
	}

}
