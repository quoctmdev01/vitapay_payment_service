package vn.paytech.payment.outbox;

import java.util.Date;

import vn.paytech.payment.common.JConstants.OutboxEventStatus;

public interface OutboxEventProjection {

	String getId();

	String getTraceId();

	OutboxEventStatus getStatus();

	String getData();

	int getReload();

	Date getCreatedTime();

	Date getUpdatedTime();

}
