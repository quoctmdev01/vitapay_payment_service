package vn.paytech.provider.gateway.entity;

import java.time.LocalDateTime;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(schema = "wallet_schema", name = "discount")
@Getter
@Setter
public class Discount {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String type;
	private String giftCode;
	private String orderId;
	private Long discount = 0L;
	private String status;
	private String response;
	private LocalDateTime fromDate;
	private LocalDateTime endDate;
	private LocalDateTime createDate;
	private LocalDateTime updateDate;
	
	public Discount() {
		
	}
}
