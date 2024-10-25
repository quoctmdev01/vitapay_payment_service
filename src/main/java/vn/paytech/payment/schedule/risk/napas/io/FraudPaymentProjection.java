package vn.paytech.payment.schedule.risk.napas.io;

import java.util.Date;

public interface FraudPaymentProjection {

	String getId();
	String getMethod();
	String getOrderId();
	String getPayerId();
	String getChannel();
	long getAmount();
	String getCardName();
	String getCardNumber();
	Date getUpdateDate();
	
}
