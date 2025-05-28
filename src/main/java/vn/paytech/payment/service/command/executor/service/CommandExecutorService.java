package vn.paytech.payment.service.command.executor.service;

import java.util.Date;
import java.util.concurrent.CompletableFuture;

import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.ComposedCommand;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.preparer.CommandExecutionPreparer;

public interface CommandExecutorService {

	default CommandExecutionPreparer asynchronous() {
		return asynchronous(true);
	}

	default CommandExecutionPreparer transactional() {
		return transactional(true);
	}
	
	default CommandExecutionPreparer asynchronous(boolean asynchronous) {
		return new CommandExecutionPreparer(this).asynchronous(asynchronous);
	}
	
	default CommandExecutionPreparer transactional(boolean transactional) {
		return new CommandExecutionPreparer(this).transactional(transactional);
	}
	
	default CommandExecutionPreparer conditional(boolean conditional) {
		return new CommandExecutionPreparer(this).conditional(conditional);
	}

	default <T> CompletableFuture<T> execute(NamedCommand<T> command) {
		return execute(new CommandExecutionPreparer(this), command);
	}

	default CompletableFuture<Date> execute(ComposedCommand command) {
		return execute(new CommandExecutionPreparer(this), command);
	}
	
	default CompletableFuture<Date> execute(NamedCommand<?>... commands) {
		return execute(new CommandExecutionPreparer(this), Commands.compose(commands));
	}

	<T> CompletableFuture<T> execute(CommandExecutionPreparer preparer, NamedCommand<T> command);

	CompletableFuture<Date> execute(CommandExecutionPreparer preparer, ComposedCommand command);

}
