package vn.paytech.payment.service.command;

import java.util.function.Supplier;

@FunctionalInterface
public interface Command<T> extends Supplier<T> {
	
	public static NamedCommand<Void> skip() {
		return new NamedCommand<Void>("Skip command", () -> {
			return null;
		});
	}

	public static NamedCommand<Void> skip(String name) {
		return new NamedCommand<Void>("Skip command : " + name, () -> {
			return null;
		});
	}
	
	public static CommandBuilder withName(String name) {
		return new CommandBuilder(name);
	}

}
