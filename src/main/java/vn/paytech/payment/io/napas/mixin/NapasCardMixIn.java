package vn.paytech.payment.io.napas.mixin;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import vn.paytech.payment.io.mapper.CoverCardBodyMaskedStringSerializer;
import vn.paytech.payment.io.mapper.MaskedStringSerializer;

public abstract class NapasCardMixIn {

	@JsonSerialize(using = CoverCardBodyMaskedStringSerializer.class)
	abstract String getNumber();

	@JsonSerialize(using = MaskedStringSerializer.class)
	abstract String getIssueDate();

}
