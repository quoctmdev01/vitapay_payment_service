package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Column;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Id;
import javax.persistence.MappedSuperclass;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;

@SuperBuilder
@Data
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public class OutboxEvent {

	@Id
	@Column(name = "id")
	private String id;

	private String traceId;

	@Enumerated(EnumType.STRING)
	private OutboxEventStatus status;

	private String data;

	private int reload;

	@Temporal(TemporalType.TIMESTAMP)
	private Date createdTime;

	@Temporal(TemporalType.TIMESTAMP)
	private Date updatedTime;

}
