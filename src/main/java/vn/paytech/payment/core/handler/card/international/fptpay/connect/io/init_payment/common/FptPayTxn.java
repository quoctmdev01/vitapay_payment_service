package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FptPayTxn {

    @JsonProperty("code")
    private String code;

    @JsonProperty("amount")
    private String amount;

    @JsonProperty("fee")
    private String fee;

    @JsonProperty("currency")
    private String currency;
}
