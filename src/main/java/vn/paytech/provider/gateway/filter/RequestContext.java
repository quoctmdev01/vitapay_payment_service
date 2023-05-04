package vn.paytech.provider.gateway.filter;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

@Component
public class RequestContext {
	private static final Logger log = LoggerFactory.getLogger(RequestContext.class);

	private static final ThreadLocal<String> requestMethod = new ThreadLocal<String>();
	private static final ThreadLocal<HttpHeaders> requestHeaders = new ThreadLocal<HttpHeaders>();
	private static final ThreadLocal<String> requestContext = new ThreadLocal<String>();
	private static final ThreadLocal<String> requestTraceId = new ThreadLocal<String>();
	private static final ThreadLocal<String> requestChannel = new ThreadLocal<String>();
	
	public HttpHeaders getRequestHeaders() {
		return requestHeaders.get();
	}
	
	public void setRequestHeaders(HttpHeaders cid) {
		requestHeaders.set(cid);
	}
	
	public String getRequestContext() {
		return requestContext.get();
	}

	public void setRequestContext(String cid) {
		requestContext.set(cid);
	}
	
	public String getRequestMethod() {
		return requestMethod.get();
	}

	public void setRequestMethod(String cid) {
		requestMethod.set(cid);
	}

	public String getRequestTraceId() {
		return requestTraceId.get();
	}

	public void setRequestTraceId(String cid) {
		requestTraceId.set(cid);
	}

	public String getRequestChannel() {
		return requestChannel.get();
	}

	public void setRequestChannel(String cid) {
		requestChannel.set(cid);
	}

	public void removeRequestTraceId() {
		requestTraceId.remove();
	}

	public void removeRequestChannel() {
		requestChannel.remove();
	}
	
	public void removeRequestMethod() {
		requestMethod.remove();
	}
	
	public void removeRequestContext() {
		requestContext.remove();
	}

	public void removeRequestHeaders() {
		requestHeaders.remove();
	}
}