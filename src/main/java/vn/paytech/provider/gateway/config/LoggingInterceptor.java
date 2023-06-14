package vn.paytech.provider.gateway.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class LoggingInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingInterceptor.class);
    private Class<?> requestType;
    private Class<?> responseType;
    private boolean enableLog = false;

    public LoggingInterceptor(Class<?> requestType, Class<?> responseType, boolean enableLog) {
        this.requestType = requestType;
        this.responseType = responseType;
        this.enableLog = enableLog;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
    	if(enableLog) {
	    	LOGGER.info("<{}> Request URL		:	{}", 		requestType.getSimpleName(), 	request.getURI());
	    	LOGGER.info("<{}> Request Method	:	{}",		requestType.getSimpleName(), 	request.getMethod());
	    	LOGGER.info("<{}> Request Headers	:	{}", 		requestType.getSimpleName(), 	request.getHeaders());
	        LOGGER.info("<{}> Request Body		:	{}", 		requestType.getSimpleName(), 	new String(body, StandardCharsets.UTF_8));
    	}
    	
        ClientHttpResponse response = 	execution.execute(request, body);
        ClientHttpResponseWrapper responseWrapper = new ClientHttpResponseWrapper(response);
        String responseBody 		= 	StreamUtils.copyToString(responseWrapper.getBody(), StandardCharsets.UTF_8);
        
        if(enableLog) {
        	LOGGER.info("<{}> Response Header	:	{}", 		responseType.getSimpleName(), 	response.getHeaders());
            LOGGER.info("<{}> Response Status	:	{} - {}", 	responseType.getSimpleName(), 	response.getStatusCode(), response.getStatusText());
            LOGGER.info("<{}> Response Body		:	{}", 		responseType.getSimpleName(), 	responseBody);
        }
        
        return responseWrapper;
    }
}

