package vn.paytech.payment.service.command.executor.async;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import org.springframework.scheduling.annotation.Async;

public class AsynchronousExecutor {

	@Async
	public <T> CompletableFuture<T> apply(Supplier<T> supplier) {
		T result = supplier.get();
		return CompletableFuture.completedFuture(result);
	}

}
