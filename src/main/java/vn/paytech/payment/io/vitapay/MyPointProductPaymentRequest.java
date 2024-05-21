package vn.paytech.payment.io.vitapay;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.io.token.SavedTokenVO;
import vn.paytech.payment.utils.DateUtils;

@Getter
@Setter
public class MyPointProductPaymentRequest {
	private String pos_access_token;
	private String merchant_code;
	private String provider_code;
	private String transaction_id;
	private String order_id;
	private String amount;
	private String fee;
	private String bill_id;
	private String merchant_transaction_id;
	private String transaction_datetime;
	private String payment_method;
	private String error_code;
	private String error_message;
	private String bank_code;
	private String card_number_encrypted;
	private String telco;
	
	@JsonInclude(Include.NON_NULL)
	@JsonProperty("bank_account_name")
	private String bankAccountName;
	
	@JsonInclude(Include.NON_NULL)
	@JsonProperty("bank_account_number")
	private String bankAccountNumber;
	
	@JsonInclude(Include.NON_NULL)
	@JsonProperty("card_number")
	private String cardNumber;
	
	@JsonInclude(Include.NON_NULL)
	@JsonProperty("card_brand")
	private String cardBrand;
	
	@JsonInclude(Include.NON_NULL)
	@JsonProperty("card_scheme")
	private String cardScheme;
	
	@JsonInclude(Include.NON_NULL)
	@JsonProperty("card_funding_method")
	private String cardFundingMethod;
	
	@JsonInclude(Include.NON_NULL)
	private SavedTokenVO token;
	
	@JsonInclude(Include.NON_NULL)
	private String tokenResult;
	
	public MyPointProductPaymentRequest() {
		
	}
	
	public MyPointProductPaymentRequest(OrderVO order, String token, Invoice invoice) {
		this.bill_id = order.getBillId();
		this.provider_code = order.getMerchantName();
		this.pos_access_token = token;
		this.merchant_code = order.getMerchantName();
		this.amount = order.getAmount().toString();
		this.merchant_transaction_id = order.getRefId();
		this.transaction_datetime = DateUtils.toDateYYYYMMDDSSS(new Date());
		// this.payment_method = "PAY";
		this.payment_method = order.getPaymentMethod();
		this.error_code = "000";
		this.error_message = "";
		this.transaction_id = invoice.getId();
		this.order_id = order.getId();
	}
	
	public MyPointProductPaymentRequest(Order order, String token, Transaction transaction) {
		this.telco = order.getMoreInfo();
		this.bill_id = order.getBillId();
		this.pos_access_token = token;
		this.merchant_code = order.getServiceProvider();
		this.amount = order.getAmount().toString();
		this.merchant_transaction_id = order.getRefId();
		this.transaction_datetime = DateUtils.toDateYYYYMMDDSSS(new Date());
//		this.payment_method = "PAY";
		this.payment_method = transaction.getMethod();
		
		if(transaction.getStatus().equals(TransactionStatus.APPROVED.name())) {
			this.error_code = "000";
			this.error_message = "Thành công";
		}else {
			this.error_code = "001";
			this.error_message = "Thất bại";
		}
		
		this.transaction_id = transaction.getId();
		this.order_id = order.getId();
	}
}
