package vn.paytech.payment.core.payment_method.mixin;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import vn.paytech.payment.io.mapper.CoverCardBodyMaskedStringSerializer;
import vn.paytech.payment.io.mapper.MaskedStringSerializer;

public abstract class CardMixIn {

	@JsonSerialize(using = CoverCardBodyMaskedStringSerializer.class)
	abstract String getNumber();

	@JsonSerialize(using = MaskedStringSerializer.class)
	abstract String getCvc();

}
