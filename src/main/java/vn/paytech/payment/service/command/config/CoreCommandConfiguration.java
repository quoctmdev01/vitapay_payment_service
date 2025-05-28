package vn.paytech.payment.service.command.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import vn.paytech.payment.service.command.executor.async.AsynchronousExecutor;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.command.executor.service.impl.CommandExecutorServiceImpl;
import vn.paytech.payment.service.command.executor.strategy.DefaultCommandExecutor;
import vn.paytech.payment.service.command.executor.strategy.TransactionalCommandExecutor;

@EnableAsync
@Configuration
public class CoreCommandConfiguration {
	
	@Bean
	AsynchronousExecutor asynchronousExecutor() {
		return new AsynchronousExecutor();
	}

	@Bean
	DefaultCommandExecutor defaultCommandExecutor() {
		return new DefaultCommandExecutor();
	}

	@Bean
	TransactionalCommandExecutor transactionalCommandExecutor() {
		return new TransactionalCommandExecutor();
	}

	@Bean
	CommandExecutorService commandExecutorService(AsynchronousExecutor asynchronousExecutor, DefaultCommandExecutor defaultCommandExecutor, TransactionalCommandExecutor transactionalCommandExecutor) {
		return new CommandExecutorServiceImpl(asynchronousExecutor, defaultCommandExecutor,
				transactionalCommandExecutor);
	}

}