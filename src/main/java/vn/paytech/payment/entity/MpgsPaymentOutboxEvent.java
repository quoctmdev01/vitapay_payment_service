package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.Table;

import vn.paytech.payment.common.JConstants.OutboxEventStatus;

@Entity
@Table(name = "mpgs_payment_outbox_event", schema = "outbox_schema")
public class MpgsPaymentOutboxEvent extends OutboxEvent {

	public MpgsPaymentOutboxEvent() {
		super();
	}

	public MpgsPaymentOutboxEvent(String id, String traceId, OutboxEventStatus status, String data, int reload, Date createdTime, Date updatedTime) {
		super(id, traceId, status, data, reload, createdTime, updatedTime);
	}

}
