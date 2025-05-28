package vn.paytech.payment.service.command.executor.service.impl;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.service.command.executor.async.AsynchronousExecutor;
import vn.paytech.payment.service.command.executor.strategy.CommandExecutor;

@RequiredArgsConstructor
public class CommandExecutorServiceImpl extends DefaultCommandExecutorService {

	private final AsynchronousExecutor asynchronousExecutor;
	private final CommandExecutor defaultCommandExecutor;
	private final CommandExecutor transactionalCommandExecutor;

	@Override
	protected AsynchronousExecutor getAsynchronousExecutor() {
		return asynchronousExecutor;
	}

	@Override
	protected CommandExecutor getDefaultCommandExecutor() {
		return defaultCommandExecutor;
	}

	@Override
	protected CommandExecutor getTransactionalCommandExecutor() {
		return transactionalCommandExecutor;
	}

}
