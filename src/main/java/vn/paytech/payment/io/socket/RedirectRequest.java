package vn.paytech.payment.io.socket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RedirectRequest {

	private String type;

	private RedirectRequestData data;

}
