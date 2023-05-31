package vn.paytech.provider.gateway.io.vitapay;

import java.util.Date;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderVO {
	private String id;
	private Long amount =0L;
	private String returnUrl;
	private String backUrl;
	private String customerId;
	private String billId;
	private String refId;
	private String payerId;
	private String payerName;
	private String payerEmail;
	private String payerPhone;
	private String payerAddress;
	private String payerIdentity;
	private String referer;
	private String ipAddress;
	private String channel;
	private Long merchantId;
	private String merchantName; //mã merchant
	private String providerCode; //mã dịch vụ
	private String serviceCode;
	private String paymentMethod;
	private String status;
	private Long fee = 0L;
	private Date createDate;
	private String bankCode;
//	private DiscountVO discount;
//	private List<List<VO>> billData;
	private String type;
	private String moreInfo;
	private String url;
	private String client;
	private String ecollectTxnType;
	private String ecollectTxnIssuer;
}
