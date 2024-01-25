package vn.paytech.payment.io;

import java.util.List;
import java.util.Map;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.io.promotion.PromotionVO;
import vn.paytech.payment.io.vitapay.OrderVO;

/**
 * Data factor bean
 **/
@Getter
@Setter
public class TransactionBean {

	public String id;
	protected String parentId;
	public Long amount;
	public Long discount = 0L;
	protected Long fee;
	protected Long total;
	protected String type;
	protected String method;
	protected String bankCode;
	protected String transferType;
	protected String feeType;
	protected String content;
	protected String refId;
	private String redirectUrl;
	private String redirectHtml;
	private String sessionId;
	private String verifyCode;
	private Map<String, Object> data;
	protected String status;
	protected OrderVO order;
	protected boolean paymentWithBankSource;
	protected String giftCode;
	protected List<PromotionVO> promotions;
	private String requestId;
	private String channel;

	public TransactionBean(OrderVO order) {
		this.order = order;
	}

}
