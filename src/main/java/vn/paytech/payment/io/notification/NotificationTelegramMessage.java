package vn.paytech.payment.io.notification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationTelegramMessage {

	private String botID;

	private String chatID;
	
	private String threadID;
	
	private String parseMode;

	private String text;
	
}