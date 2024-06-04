package vn.paytech.payment.channel;

import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.io.token.SavedTokenVO;
import vn.paytech.payment.security.ChannelAuthenticator;
import vn.paytech.payment.service.promotion.CorePromotion;

@Data
@NoArgsConstructor
public abstract class CoreChannel {

	protected Transaction transaction;
	protected Payment payment;
	protected Order order;
	protected SavedTokenVO token;

	// ---------------------- ABSTRACT ----------------------

	public abstract Merchant getConfig();
	
	public abstract ChannelAuthenticator getAuthenticator();
	
	public abstract CorePromotion getCorePromotion();
	
	public abstract boolean isAdmin();
	
	public abstract boolean isEnableFreeMinAmountNapas();

	public abstract void doApprove() throws Exception;

	public abstract void doIpn() throws Exception;

	public abstract void doPushNotify(String errorCode, String errorMessage) throws Exception;

}
