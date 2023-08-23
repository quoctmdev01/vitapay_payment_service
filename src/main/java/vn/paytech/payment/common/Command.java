package vn.paytech.payment.common;

@FunctionalInterface
public interface Command {

	void execute();

	public static Command skip() {
		return () -> {
		};
	}

}
