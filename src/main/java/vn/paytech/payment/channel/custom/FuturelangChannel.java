package vn.paytech.payment.channel.custom;

import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpHeaders;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;

import vn.paytech.payment.channel.DefaultCoreChannel;

@Component
@Scope("prototype")
public class FuturelangChannel extends DefaultCoreChannel {

	@Override
	protected HttpHeaders generateHeaders(String signature) {
		HttpHeaders headers = super.generateHeaders(signature);
		headers.set(HttpHeaders.USER_AGENT, "Application");
		return headers;
	}

	@Retryable(value = { HttpStatusCodeException.class, ResourceAccessException.class }, maxAttempts = 5, backoff = @Backoff(delay = 60000, multiplier = 1))
	@Override
	public void doIpn() throws Exception {
		super.doIpn();
	}
}
