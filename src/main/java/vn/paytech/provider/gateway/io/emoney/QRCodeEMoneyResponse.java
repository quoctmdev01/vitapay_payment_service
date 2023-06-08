package vn.paytech.provider.gateway.io.emoney;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.entity.Transaction;

@Getter
@Setter
public class QRCodeEMoneyResponse extends BaseResponse {
	Partner partner;
	Account account;
	List<Resource> resources;
	Transaction transaction;
	Date operationExpiryDateTime;
	int operationExpiryTime;
}
