package vn.paytech.payment.service.command.executor.performer.impl;

import java.util.Date;
import java.util.concurrent.CompletableFuture;

import vn.paytech.payment.service.command.ComposedCommand;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.performer.CommandExecutionPerformer;
import vn.paytech.payment.service.command.executor.strategy.CommandExecutor;

public class SynchronousCommandExecutionPerformer implements CommandExecutionPerformer {

	@Override
	public <T> CompletableFuture<T> execute(CommandExecutor commandExecutor, NamedCommand<T> command) {
		return CompletableFuture.completedFuture(commandExecutor.execute(command));
	}

	@Override
	public CompletableFuture<Date> execute(CommandExecutor commandExecutor, ComposedCommand command) {
		return CompletableFuture.completedFuture(commandExecutor.execute(command));
	}

}
