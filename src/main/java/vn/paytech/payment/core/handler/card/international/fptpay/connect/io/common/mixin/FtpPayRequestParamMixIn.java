package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.mixin;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import vn.paytech.payment.io.mapper.MaskedStringSerializer;

public abstract class FtpPayRequestParamMixIn {

	@JsonSerialize(using = MaskedStringSerializer.class)
	abstract String getToken();

}
