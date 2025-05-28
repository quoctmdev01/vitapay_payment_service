package vn.paytech.payment.service.command;

import java.util.function.Supplier;

public class ComposedCommand extends NamedCommand<Void> {

	private Supplier<String> name;
	private boolean enable;
	private NamedCommand<?>[] commands;

	public ComposedCommand(Supplier<String> name, boolean enable, NamedCommand<?>[] commands) {
		this.name = name;
		this.enable = enable;
		this.commands = commands;
	}

	@Override
	public Void get() {
		for (NamedCommand<?> command : commands) {
			command.get();
		}
		return null;
	}

	@Override
	public String getName() {
		return name.get();
	}

	@Override
	public boolean isEnable() {
		return enable;
	}

	public NamedCommand<?>[] getCommands() {
		return commands;
	}

}
