package vn.paytech.payment.service.command.executor.strategy;

import java.util.Date;

import vn.paytech.payment.service.command.ComposedCommand;
import vn.paytech.payment.service.command.NamedCommand;

public interface CommandExecutor {

	<T> T execute(NamedCommand<T> command);

	Date execute(ComposedCommand composedCommand);

}
