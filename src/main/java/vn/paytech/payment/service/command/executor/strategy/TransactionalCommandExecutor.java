package vn.paytech.payment.service.command.executor.strategy;

import java.util.Date;

import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.service.command.ComposedCommand;
import vn.paytech.payment.service.command.NamedCommand;

@Transactional
public class TransactionalCommandExecutor extends DefaultCommandExecutor {
	
	@Override
	public <T> T execute(NamedCommand<T> command) {
		return super.execute(command);
	}
	
	@Override
	public Date execute(ComposedCommand composedCommand) {
		return super.execute(composedCommand);
	}

	@Override
	protected CommandExecutionStrategy getStrategy() {
		return CommandExecutionStrategy.TRANSACTIONAL;
	}

}
