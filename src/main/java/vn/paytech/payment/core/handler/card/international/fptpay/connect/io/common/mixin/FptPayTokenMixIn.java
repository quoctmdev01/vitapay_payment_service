package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.mixin;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import vn.paytech.payment.io.mapper.MaskedStringSerializer;

public abstract class FptPayTokenMixIn {

	@JsonSerialize(using = MaskedStringSerializer.class)
	abstract String getValue();

}
