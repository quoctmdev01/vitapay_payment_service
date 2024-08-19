package vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb;

import javax.validation.Validator;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb.io.VcbIpnRequest;
import vn.paytech.payment.service.facade.wallet.deposit.service.WalletDepositService;

@Primary
@Component
public class VietcombankDepositAdapterTest extends VietcombankDepositAdapter {

	public VietcombankDepositAdapterTest(WalletDepositService walletDepositService, PaymentService paymentService,
			ObjectMapper mapper, Validator validator) {
		super(walletDepositService, paymentService, mapper, validator);
	}

	@Override
	protected boolean verify(VcbIpnRequest request) {
		return true;
	}

}
