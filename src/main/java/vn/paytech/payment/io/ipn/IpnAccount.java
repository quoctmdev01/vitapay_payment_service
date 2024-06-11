package vn.paytech.payment.io.ipn;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IpnAccount {
	private String accountName;
	private String accountNumber;
}
