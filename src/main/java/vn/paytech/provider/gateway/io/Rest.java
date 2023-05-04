package vn.paytech.provider.gateway.io;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.common.JCode;
import vn.paytech.provider.gateway.common.JCode.CommonCode;
import vn.paytech.provider.gateway.utils.Utils;

@Getter
@Setter
public class Rest<T> implements Serializable {
	protected static Logger log = LoggerFactory.getLogger(Rest.class.getName());
	private String status;

	private String message;
	
	private T data;

	public Rest(String code) {
		this.status = code;
	}

	public Rest() {
	}
	
	//set status = 000
	public Rest(T data) {
		this.status = JCode.SUCCESS;
		this.message = "Success";
		this.data =  data;
	}
	
	public Rest(String status, T data) {
		this.data =  data;
		this.status = status;
	}
	public Rest(String status, String message) {
		this.status = status;
		this.message =  message;
	}
	public Rest(String status, String message, T data) {
		this.status = status;
		this.message =  message;
		this.data =  data;
	}
	/*
	public Rest(HttpStatus httpStatus, String message) {
		this.status = (httpStatus.value() == HttpStatus.OK.value()) ? JCode.SUCCESS : String.valueOf(httpStatus.value());
		this.message = message;
	}

	public Rest(HttpStatus httpStatus) {
		this.status = (httpStatus.value() == HttpStatus.OK.value()) ? JCode.SUCCESS : String.valueOf(httpStatus.value());
		this.message = httpStatus.name();
	}
*/
	public Rest(Exception e) {
		this.status = CommonCode.SYSTEM_ERROR.code;
		this.message = CommonCode.SYSTEM_ERROR.code;
	}

	public Rest(HttpStatus httpStatus, Response errorDetails) {
		this.status = String.valueOf(httpStatus.value());
		this.data = (T) errorDetails;
	}


	public String toString() {
		return status + "," + message;
	}
	
	@JsonIgnore
	public boolean isSuccess() {
		return Utils.isNotEmpty(status) && status.equals(JCode.SUCCESS); 
	}
}