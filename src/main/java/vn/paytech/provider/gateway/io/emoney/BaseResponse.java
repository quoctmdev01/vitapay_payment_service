package vn.paytech.provider.gateway.io.emoney;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BaseResponse {
	String code;
	String message;
	String reason;
}
