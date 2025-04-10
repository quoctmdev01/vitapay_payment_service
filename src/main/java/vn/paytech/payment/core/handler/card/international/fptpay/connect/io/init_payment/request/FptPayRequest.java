package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayCard;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayCustomer;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayDevice;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayMethod;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayOrder;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayToken;
import lombok.AllArgsConstructor;
import lombok.Builder;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FptPayRequest {
    
    @JsonProperty("merchant_id")
    private String merchantId;
    
    @JsonProperty("terminal_id")
    private String terminalId;
    
    @JsonProperty("method")
    private FptPayMethod method;
    
    @JsonProperty("order")
    private FptPayOrder order;
    
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("card")
    private FptPayCard card;
    
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("token")
    private FptPayToken token;
    
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("return_token")
    private boolean returnToken;
    
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("customer")
    private FptPayCustomer customer;
    
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("device")
    private FptPayDevice device;
    
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("return_url")
    private String returnUrl;
    
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("cancel_url")
    private String cancelUrl;
    
    @JsonProperty("signature")
    private String signature;
}
