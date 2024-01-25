package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.Table;

import vn.paytech.payment.common.JConstants.OutboxEventStatus;

@Entity
@Table(name = "napas_payment_outbox_event", schema = "outbox_schema")
public class NapasPaymentOutboxEvent extends OutboxEvent {

	public NapasPaymentOutboxEvent() {
		super();
	}

	public NapasPaymentOutboxEvent(String id, String traceId, OutboxEventStatus status, String data, int reload, Date createdTime, Date updatedTime) {
		super(id, traceId, status, data, reload, createdTime, updatedTime);
	}

}
