package vn.paytech.payment.service.command;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommandBuilder {

	private String name;

	public <T> NamedCommand<T> command(Command<T> command) {
		return new NamedCommand<>(name, command);
	}

}
