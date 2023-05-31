package vn.paytech.provider.gateway.io.vitapay;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class VO implements Serializable{

	public String key;

	public String value;
	
	public String type;

	public VO() {
	}

	public String toString() {
		return key + "," + value;
	}

	public VO(String key,String value) {
		this.key = key;
		this.value = value;
	}

	public VO(String key) {
		this.key = key;
	}
	
	public VO(String key,String value, String type) {
		this.key = key;
		this.value = value;
		this.type = type;
	}
	
	
}
