package vn.paytech.payment.service.command.executor.strategy;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import vn.paytech.payment.service.command.ComposedCommand;
import vn.paytech.payment.service.command.NamedCommand;

public class DefaultCommandExecutor implements CommandExecutor {

	private static final Logger logger = LoggerFactory.getLogger(DefaultCommandExecutor.class);

	@Override
	public <T> T execute(NamedCommand<T> command) {
		logger.info("----------START {}----------", getStrategy().name());
		try {
			logger.info("[COMMAND] -> {}", command.getName());
			T result = command.get();
			logger.info("-----------END {}-----------", getStrategy().name());
			return result;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------SUSPENDED {}-----------", getStrategy().name());
			throw e;
		}
	}

	@Override
	public Date execute(ComposedCommand composedCommand) {
		logger.info("[COMPOSED][{}] => {}", composedCommand.getCommands().length, composedCommand.getName());
		logger.info("----------START {}----------", getStrategy().name());
		try {
			for (NamedCommand<?> command : composedCommand.getCommands()) {
				logger.info("[COMMAND] -> {}", command.getName());
				command.get();
			}
			logger.info("-----------END {}-----------", getStrategy().name());
			return new Date();
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			logger.warn("-----------SUSPENDED {}-----------", getStrategy().name());
			throw e;
		}
	}

	protected CommandExecutionStrategy getStrategy() {
		return CommandExecutionStrategy.EXECUTE;
	}

}
