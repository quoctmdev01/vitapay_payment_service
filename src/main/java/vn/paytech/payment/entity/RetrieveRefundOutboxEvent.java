package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.Table;

import lombok.experimental.SuperBuilder;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;

@SuperBuilder
@Entity
@Table(name = "retrieve_refund_outbox_event", schema = "outbox_schema")
public class RetrieveRefundOutboxEvent extends OutboxEvent {

	public RetrieveRefundOutboxEvent() {
		super();
	}

	public RetrieveRefundOutboxEvent(String id, String traceId, OutboxEventStatus status, String data, int reload, Date createdTime, Date updatedTime) {
		super(id, traceId, status, data, reload, createdTime, updatedTime);
	}

}
