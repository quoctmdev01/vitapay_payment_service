package vn.paytech.provider.gateway.io.emoney;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Account {
	String accountId;
	String partnerId;
	String fullname;
	String email;
	String phoneNumber;
	String address;
	String active;
}
