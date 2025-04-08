package vn.paytech.payment.service.command;

import java.util.function.Supplier;

public interface Command<T> extends Supplier<T> {
	

}
