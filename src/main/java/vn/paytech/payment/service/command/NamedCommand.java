package vn.paytech.payment.service.command;

/**
 * Command decorator class (for logging)
 */
public abstract class NamedCommand<T> implements Command<T> {

	public abstract String getName();
	
	public abstract boolean isEnable();

}
