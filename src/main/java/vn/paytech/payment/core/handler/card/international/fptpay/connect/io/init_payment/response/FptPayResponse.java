package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayOrder;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayPayment;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayResult;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayToken;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayTxn;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FptPayResponse {

    @JsonProperty("session_id")
    private String sessionId;

    @JsonProperty("payment_url")
    private String paymentUrl;

    @JsonProperty("collection_url")
    private String collectionUrl;

    @JsonProperty("exp_time")
    private long expTime;
    
    @JsonProperty("token")
    private FptPayToken token;
    
    @JsonProperty("txn")
    private FptPayTxn txn;

    @JsonProperty("order")
    private FptPayOrder order;

    @JsonProperty("payment")
    private FptPayPayment payment;

    @JsonProperty("result")
    private FptPayResult result;
    
}
