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
public class FptPayPayment {

    @JsonProperty("method")
    private String method;

    @JsonProperty("card_brand")
    private String cardBrand;

    @JsonProperty("card_bin")
    private String cardBin;

    @JsonProperty("card_suffix")
    private String cardSuffix;
}
