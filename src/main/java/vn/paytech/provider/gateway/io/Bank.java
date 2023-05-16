package vn.paytech.provider.gateway.io;

import java.util.Map;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Bank {
	String icon;
	String bankCode;
	boolean isDefault;
	Map<String, Object> fields;
	
	public Bank(String icon, String bankCode, boolean isDefault, Map<String, Object> fields) {
		this.icon = icon;
		this.bankCode = bankCode;
		this.isDefault = isDefault;
		this.fields = fields;
	}
}
