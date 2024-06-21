package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.Table;

import lombok.experimental.SuperBuilder;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;

@SuperBuilder
@Entity
@Table(name = "qrcode_payment_outbox_event", schema = "outbox_schema")
public class QrCodePaymentOutboxEvent extends OutboxEvent {

	public QrCodePaymentOutboxEvent() {
		super();
	}

	public QrCodePaymentOutboxEvent(String id, String traceId, OutboxEventStatus status, String data, int reload, Date createdTime, Date updatedTime) {
		super(id, traceId, status, data, reload, createdTime, updatedTime);
	}

}
