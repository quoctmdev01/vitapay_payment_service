package vn.paytech.provider.gateway.entity;

import java.io.Serializable;
import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.NamedQuery;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(schema = "provider_gw_schema", name = "trace", uniqueConstraints = { @UniqueConstraint(columnNames = { "requestTraceId", "requestChannel" }) })
@NamedQuery(name = "Trace.findAll", query = "SELECT t FROM Trace t")
@Getter
@Setter
public class Trace implements Serializable {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	String id;
	String internalTraceId;
	String requestTraceId;
	String requestChannel;
	private Date createDate;
	private Date updateDate;
	String context;
	String requestMethod;
	String requestHeaders;
	String requestBody;
	String responseHeaders;
	String responseBody;
	
	public Trace() {
		
	}
	
	public Trace(String internalTraceId, String requestTraceId, String requestChannel) {
		this.internalTraceId = internalTraceId;
		this.requestTraceId = requestTraceId;
		this.requestChannel = requestChannel;
	}
	
	@PrePersist
    protected void onCreate() {
        createDate = new Date();
    }

    @PreUpdate
    protected void onUpdate() {
        updateDate = new Date();
    }
}
