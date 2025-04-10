package vn.paytech.payment.core.operation.action;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;
import lombok.Data;
import vn.paytech.payment.io.emoney.QRCodeEMoneyResponse;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NextAction {

	private ActionType type;
	private String url;
	private String authorizationId;
	private QRCodeEMoneyResponse qrCode;

}
