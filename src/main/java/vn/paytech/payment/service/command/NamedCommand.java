package vn.paytech.payment.service.command;

/**
 * Command decorator class (for logging)
 */
public class NamedCommand<T> implements Command<T> {

	private final String name;

	private final Command<T> command;

	public NamedCommand(String name, Command<T> command) {
		this.name = name;
		this.command = command;
	}

	@Override
	public T get() {
		return command.get();
	}

	public String getName() {
		return name;
	}

	public Command<T> getCommand() {
		return command;
	}

}