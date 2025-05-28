package vn.paytech.payment.service.command.executor.performer;

import java.util.Date;
import java.util.concurrent.CompletableFuture;

import vn.paytech.payment.service.command.ComposedCommand;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.strategy.CommandExecutor;

public interface CommandExecutionPerformer {
	
	<T> CompletableFuture<T> execute(CommandExecutor commandExecutor, NamedCommand<T> command);

	CompletableFuture<Date> execute(CommandExecutor commandExecutor, ComposedCommand command);
	
}
