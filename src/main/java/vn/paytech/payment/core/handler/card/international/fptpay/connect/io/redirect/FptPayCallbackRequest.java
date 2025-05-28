package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.redirect;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FptPayCallbackRequest{
    
    @JsonProperty("merchant_id")
    private String merchantId;
    
    @JsonProperty("terminal_id")
    private String terminalId;
    
    @JsonProperty("order_id")
    private String orderId;
    
    @JsonProperty("order_status")
    private String orderStatus;
    
    @JsonProperty("txn_code")
    private String txnCode;
    
    @JsonProperty("txn_amount")
    private String txnAmount;
    
    @JsonProperty("txn_fee")
    private String txnFee;
    
    @JsonProperty("txn_discount")
    private String txnDiscount;
    
    @JsonProperty("txn_currency")
    private String txnCurrency;
    
    @JsonProperty("payment_method")
    private String paymentMethod;
    
    @JsonProperty("payment_card_brand")
    private String paymentCardBrand;
    
    @JsonProperty("payment_card_bin")
    private String paymentCardBin;
    
    @JsonProperty("payment_card_suffix")
    private String paymentCardSuffix;
    
    @JsonProperty("result_code")
    private String resultCode;
    
    @JsonProperty("result_explicit_code")
    private String resultExplicitCode;
    
    @JsonProperty("signature")
    private String signature;
}
