package vn.paytech.payment.io.notification;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class NotifyContent {
	private String type;
	private String param;
}