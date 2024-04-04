package vn.paytech.payment.service.facade.payment.mpgs.util;

import vn.paytech.payment.service.facade.payment.mpgs.util.io.MpgsSecureData;

public class MpgsSecurityUtil {

	public static String getSignatureRawData(MpgsSecureData secureData) throws Exception {
		return secureData.getPaymentId() + secureData.getAuthenticationScheme().name() + secureData.getChannel();
	}

}
