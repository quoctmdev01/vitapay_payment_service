package vn.paytech.payment.service.command;

import java.util.function.Supplier;

public class DefaultNamedCommand<T> extends NamedCommand<T> {

	private Supplier<String> name;
	private boolean enable;
	private Command<T> command;

	public DefaultNamedCommand(Supplier<String> name, boolean enable, Command<T> command) {
		this.name = name;
		this.enable = enable;
		this.command = command;
	}

	@Override
	public T get() {
		return command.get();
	}

	@Override
	public String getName() {
		return name.get();
	}
	
	@Override
	public boolean isEnable() {
		return enable;
	}

	public Command<T> getCommand() {
		return command;
	}

}
