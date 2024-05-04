package vn.paytech.payment.io.mpgs;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiskDto {

	private String custom;
	private RiskResponseDto response;
	
}
