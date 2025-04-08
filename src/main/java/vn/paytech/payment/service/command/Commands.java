package vn.paytech.payment.service.command;

import java.util.function.Supplier;

public interface Commands {

	static CommandBuilder withName(Supplier<String> name) {
		return new CommandBuilder(name);
	}

	static CommandBuilder withName(String name) {
		return new CommandBuilder(() -> name);
	}

	static ComposedCommand compose(NamedCommand<?>... commands) {
		return new ComposedCommand(() -> "Composed Commands", true, commands);
	}
	
	static NamedCommand<Void> skip(String name) {
		return withName("[SKIP] " + name).command(() -> null);
	}

}
