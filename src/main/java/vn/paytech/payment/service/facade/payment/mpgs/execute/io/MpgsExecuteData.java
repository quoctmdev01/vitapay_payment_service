package vn.paytech.payment.service.facade.payment.mpgs.execute.io;

import lombok.Builder;
import lombok.Data;
import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.Payment;

@Data
@Builder
public class MpgsExecuteData {

	private MpgsIpnResult ipnResult;
	private AuthenticatedChannel authenticatedChannel;
	private Payment payment;
	private Merchant merchant;
	private CardToken cardToken;
	
}
