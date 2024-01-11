package vn.paytech.payment.service;

import java.util.concurrent.CompletableFuture;

import javax.transaction.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import vn.paytech.payment.service.command.NamedCommand;

@Service
public class CommandExecutorService {

	private static final Logger logger = LoggerFactory.getLogger(CommandExecutorService.class);

	// ----------------------- TRANSACTIONAL -----------------------
	/**
	 * Transactional Execute NamedCommand
	 */
	@Transactional
	public void transactionalExecute(NamedCommand<?>... commands) {
		logger.info("----------START TRANSACTION----------");
		try {
			for (NamedCommand<?> command : commands) {
				logger.info("[TRANSACTIONAL COMMAND] -> {}", command.getName());
				command.get();
			}
			logger.info("-----------END TRANSACTION-----------");
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------ROLLBACK TRANSACTION-----------");
			throw e;
		}
	}

	/**
	 * Supply Transactional Execute NamedCommand
	 */
	@Transactional
	public <T> T supplyTransactionalExecute(NamedCommand<T> command) {
		logger.info("----------START TRANSACTION----------");
		try {
			logger.info("[SUPPLY TRANSACTIONAL COMMAND] -> {}", command.getName());
			T result = command.get();
			logger.info("-----------END TRANSACTION-----------");
			return result;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------ROLLBACK TRANSACTION-----------");
			throw e;
		}
	}

	// ----------------------- ASYNCHRONOUS -----------------------
	/**
	 * Async Execute NamedCommand
	 */
	@Async
	public void asyncExecute(NamedCommand<?>... commands) {
		logger.info("----------START ASYNC----------");
		try {
			for (NamedCommand<?> command : commands) {
				logger.info("[ASYNC COMMAND] -> {}", command.getName());
				command.get();
			}
			logger.info("-----------END ASYNC-----------");
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------SUSPENDED ASYNC-----------");
			throw e;
		}
	}

	/**
	 * Supply Async Execute NamedCommand
	 */
	@Async
	public <T> CompletableFuture<T> supplyAsync(NamedCommand<T> command) {
		logger.info("----------START SUPPLY ASYNC----------");
		try {
			logger.info("[SUPPLY ASYNC COMMAND] -> {}", command.getName());
			T result = command.get();
			logger.info("-----------END SUPPLY ASYNC-----------");
			return CompletableFuture.completedFuture(result);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------SUSPENDED SUPPLY ASYNC-----------");
			throw e;
		}
	}

	// ----------------------- SYNCHRONOUS -----------------------
	/**
	 * Synchronous Execute NamedCommand
	 */
	public void execute(NamedCommand<?>... commands) {
		logger.info("----------START EXECUTE----------");
		try {
			for (NamedCommand<?> command : commands) {
				logger.info("[COMMAND] -> {}", command.getName());
				command.get();
			}
			logger.info("-----------END EXECUTE-----------");
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------SUSPENDED EXECUTE-----------");
			throw e;
		}
	}

	/**
	 * Supply Synchronous Execute NamedCommand
	 */
	public <T> T supplyExecute(NamedCommand<T> command) {
		logger.info("----------START EXECUTE----------");
		try {
			logger.info("[SUPPLY COMMAND] -> {}", command.getName());
			T result = command.get();
			logger.info("-----------END EXECUTE-----------");
			return result;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------SUSPENDED EXECUTE-----------");
			throw e;
		}
	}

	// ----------------------- TRANSACTIONAL ASYNCHRONOUS -----------------------
	/**
	 * Transactional Async NamedCommand
	 */
	@Transactional
	@Async
	public void transactionalAsyncExecute(NamedCommand<?>... commands) {
		logger.info("----------START ASYNC TRANSACTION----------");
		try {
			for (NamedCommand<?> command : commands) {
				logger.info("[ASYNC TRANSACTIONAL COMMAND] -> {}", command.getName());
				command.get();
			}
			logger.info("-----------END ASYNC TRANSACTION-----------");
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------SUSPENDED ASYNC TRANSACTION-----------");
			throw e;
		}
	}

	/**
	 * Supply Transactional Async NamedCommand
	 */
	@Transactional
	@Async
	public <T> CompletableFuture<T> supplyTransactionalAsyncExecute(NamedCommand<T> command) {
		logger.info("----------START ASYNC TRANSACTION----------");
		try {
			logger.info("[SUPPLY ASYNC TRANSACTIONAL COMMAND] -> {}", command.getName());
			T result = command.get();
			logger.info("-----------END ASYNC TRANSACTION-----------");
			return CompletableFuture.completedFuture(result);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------SUSPENDED ASYNC TRANSACTION-----------");
			throw e;
		}
	}

}
