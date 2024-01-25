package vn.paytech.payment.io;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

public class ResponseWrapper<T> {
    private HttpHeaders headers;
    private HttpStatus status;
    private int statusCode;
    private T body;

    public ResponseWrapper(HttpHeaders headers, int statusCode, T body) {
        this.headers = headers;
        this.statusCode = statusCode;
        this.body = body;
        try {
        	this.status = HttpStatus.resolve(statusCode);
		} catch (Exception e) {
			e.printStackTrace();
			this.status = null;
		}
        
    }
    
    public ResponseWrapper(HttpHeaders headers, HttpStatus status, int statusCode, T body) {
        this.headers = headers;
        this.statusCode = statusCode;
        this.body = body;
        this.status = status;
    }

    public HttpHeaders getHeaders() {
        return headers;
    }

    public int getStatusCode() {
        return statusCode;
    }
    
    public HttpStatus getStatus() {
    	return status;
    }

    public T getBody() {
        return body;
    }
}
