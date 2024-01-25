package vn.paytech.payment.io.promotion;

import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EVoucherUnlockResponse extends EVoucherBaseResponse {
	DataEVoucherCheckAndLock data;
}
