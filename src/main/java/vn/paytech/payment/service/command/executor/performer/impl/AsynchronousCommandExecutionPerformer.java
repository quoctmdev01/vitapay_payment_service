package vn.paytech.payment.service.command.executor.performer.impl;

import java.util.Date;
import java.util.concurrent.CompletableFuture;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.service.command.ComposedCommand;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.async.AsynchronousExecutor;
import vn.paytech.payment.service.command.executor.performer.CommandExecutionPerformer;
import vn.paytech.payment.service.command.executor.strategy.CommandExecutor;

@RequiredArgsConstructor
public class AsynchronousCommandExecutionPerformer implements CommandExecutionPerformer {

	protected final AsynchronousExecutor asynchronousExecutor;

	@Override
	public <T> CompletableFuture<T> execute(CommandExecutor commandExecutor, NamedCommand<T> command) {
		return asynchronousExecutor.apply(() -> commandExecutor.execute(command));
	}

	@Override
	public CompletableFuture<Date> execute(CommandExecutor commandExecutor, ComposedCommand command) {
		return asynchronousExecutor.apply(() -> commandExecutor.execute(command));
	}

}
