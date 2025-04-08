package vn.paytech.payment.service.command.executor.service.impl;

import java.util.Date;
import java.util.concurrent.CompletableFuture;

import vn.paytech.payment.service.command.ComposedCommand;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.async.AsynchronousExecutor;
import vn.paytech.payment.service.command.executor.performer.CommandExecutionPerformer;
import vn.paytech.payment.service.command.executor.performer.impl.AsynchronousCommandExecutionPerformer;
import vn.paytech.payment.service.command.executor.performer.impl.SynchronousCommandExecutionPerformer;
import vn.paytech.payment.service.command.executor.preparer.CommandExecutionPreparer;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.command.executor.strategy.CommandExecutor;

public abstract class DefaultCommandExecutorService implements CommandExecutorService {

	@Override
	public <T> CompletableFuture<T> execute(CommandExecutionPreparer preparer, NamedCommand<T> command) {
		return prepare(preparer).execute(getExecutor(preparer), command);
	}

	@Override
	public CompletableFuture<Date> execute(CommandExecutionPreparer preparer, ComposedCommand command) {
		return prepare(preparer).execute(getExecutor(preparer), command);
	}

	protected CommandExecutionPerformer prepare(CommandExecutionPreparer preparer) {
		return preparer.isAsynchronous() ? new AsynchronousCommandExecutionPerformer(getAsynchronousExecutor())
				: new SynchronousCommandExecutionPerformer();
	}

	protected CommandExecutor getExecutor(CommandExecutionPreparer preparer) {
		return preparer.isTransactional() ? getTransactionalCommandExecutor() : getDefaultCommandExecutor();
	}

	protected abstract AsynchronousExecutor getAsynchronousExecutor();

	protected abstract CommandExecutor getDefaultCommandExecutor();

	protected abstract CommandExecutor getTransactionalCommandExecutor();

}
