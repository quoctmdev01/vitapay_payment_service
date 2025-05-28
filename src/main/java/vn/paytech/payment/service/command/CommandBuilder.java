package vn.paytech.payment.service.command;

import java.util.function.Supplier;

public class CommandBuilder {

	private boolean conditional;
	private Supplier<String> name;

	public CommandBuilder(Supplier<String> name) {
		this.name = name;
		this.conditional = true;
	}

	public CommandBuilder withCondition(boolean condition) {
		this.conditional = condition;
		return this;
	}

	public <T> NamedCommand<T> command(Command<T> command) {
		return new DefaultNamedCommand<>(name, conditional, command);
	}

	public ComposedCommand compose(NamedCommand<?>... commands) {
		return new ComposedCommand(name, conditional, commands);
	}

}
