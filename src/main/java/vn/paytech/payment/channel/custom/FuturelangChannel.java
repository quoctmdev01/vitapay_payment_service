package vn.paytech.payment.channel.custom;

import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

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
}
