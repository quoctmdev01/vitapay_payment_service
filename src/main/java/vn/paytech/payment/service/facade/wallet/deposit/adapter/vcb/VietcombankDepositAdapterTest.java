package vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb;

import javax.validation.Validator;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.client.NotificationServiceClient;
import vn.paytech.payment.service.BankMessageService;
import vn.paytech.payment.service.BankService;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.DeviceInfoService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb.io.VcbIpnRequest;
import vn.paytech.payment.service.facade.wallet.deposit.service.WalletDepositService;

@Primary
@Component
public class VietcombankDepositAdapterTest extends VietcombankDepositAdapter {

	public VietcombankDepositAdapterTest(WalletDepositService walletDepositService, PaymentService paymentService,
			DeviceInfoService deviceInfoService, BankService bankService, BankMessageService bankMessageService,
			CommandExecutorService commandExecutorService, PaymentCommander paymentCommander,
			NotificationServiceClient notificationServiceClient, ObjectMapper mapper, Validator validator) {
		super(walletDepositService, paymentService, deviceInfoService, bankService, bankMessageService,
				commandExecutorService, paymentCommander, notificationServiceClient, mapper, validator);
	}

	@Override
	protected boolean verify(VcbIpnRequest request) {
		return true;
	}

}
