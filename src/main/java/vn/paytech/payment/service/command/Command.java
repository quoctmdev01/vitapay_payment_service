package vn.paytech.payment.service.command;

@FunctionalInterface
public interface Command {

	void execute() throws Exception;

	public static NamedCommand skip() {
		return new NamedCommand("Skip command", () -> {
		});
	}
	
	public static NamedCommand skip(String name) {
		return new NamedCommand("Skip command : " + name, () -> {
		});
	}

}
