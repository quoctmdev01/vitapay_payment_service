package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Customized {
	@JsonProperty("3DS")
	D3S d3s;
}
