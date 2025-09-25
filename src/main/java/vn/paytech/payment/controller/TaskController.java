package vn.paytech.payment.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.URI;
import vn.paytech.payment.io.mpgs.SessionCreateResponseDto;
import vn.paytech.payment.schedule.risk.mpgs.MpgsCardRiskTask;
import vn.paytech.payment.schedule.risk.mpgs.MpgsUserRiskTask;
import vn.paytech.payment.schedule.risk.napas.NapasAmountRiskTask;
import vn.paytech.payment.schedule.risk.napas.NapasCardRiskTask;
import vn.paytech.payment.schedule.risk.napas.NapasUserRiskTask;
import vn.paytech.payment.schedule.risk.napas_bank_account.NapasBankAccountRiskTask;
import vn.paytech.payment.schedule.risk.napas_bank_account.NapasUserBankAccountRiskTask;

@RestController
@RequestMapping(value = URI.PAYMENT_SERVICE + URI.API + URI.V1 + "/task")
@RequiredArgsConstructor
public class TaskController {

	protected final NapasAmountRiskTask napasAmountRiskTask;
	protected final NapasCardRiskTask napasCardRiskTask;
	protected final NapasUserRiskTask napasUserRiskTask;
	protected final NapasBankAccountRiskTask napasBankAccountRiskTask;
	protected final NapasUserBankAccountRiskTask napasUserBankAccountRiskTask;

	protected final MpgsCardRiskTask mpgsCardRiskTask;
	protected final MpgsUserRiskTask mpgsUserRiskTask;

	@GetMapping(value = "/napas", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> napas() {
		napasAmountRiskTask.doTask();
		napasCardRiskTask.doTask();
		napasUserRiskTask.doTask();
		napasBankAccountRiskTask.doTask();
		napasUserBankAccountRiskTask.doTask();
		return ResponseEntity.noContent().build();
	}

	@GetMapping(value = "/mpgs", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<SessionCreateResponseDto> mpgs() {
		mpgsCardRiskTask.doTask();
		mpgsUserRiskTask.doTask();
		return ResponseEntity.noContent().build();
	}

}
