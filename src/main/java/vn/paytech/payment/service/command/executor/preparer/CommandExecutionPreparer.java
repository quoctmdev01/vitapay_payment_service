package vn.paytech.payment.service.command.executor.preparer;

import java.util.Date;
import java.util.concurrent.CompletableFuture;

import lombok.Getter;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.ComposedCommand;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;

@Getter
public class CommandExecutionPreparer {

	private final CommandExecutorService commandExecutorService;
	private boolean conditional;
	private boolean asynchronous;
	private boolean transactional;
	
	public CommandExecutionPreparer(CommandExecutorService commandExecutorService) {
		this.commandExecutorService = commandExecutorService;
		this.conditional = true;
	}

	public CommandExecutionPreparer asynchronous() {
		return asynchronous(true);
	}

	public CommandExecutionPreparer transactional() {
		return transactional(true);
	}

	public CommandExecutionPreparer conditional(boolean conditional) {
		this.conditional = conditional;
		return this;
	}

	public CommandExecutionPreparer asynchronous(boolean asynchronous) {
		this.asynchronous = asynchronous;
		return this;
	}

	public CommandExecutionPreparer transactional(boolean transactional) {
		this.transactional = transactional;
		return this;
	}

	public <T> CompletableFuture<T> execute(NamedCommand<T> command) {
		return conditional ? this.commandExecutorService.execute(this, command)
				: CompletableFuture.completedFuture(null);
	}

	public CompletableFuture<Date> execute(ComposedCommand command) {
		return conditional ? this.commandExecutorService.execute(this, command)
				: CompletableFuture.completedFuture(new Date());
	}

	public CompletableFuture<Date> execute(NamedCommand<?>... commands) {
		return conditional ? this.commandExecutorService.execute(this, Commands.compose(commands))
				: CompletableFuture.completedFuture(new Date());
	}

}
