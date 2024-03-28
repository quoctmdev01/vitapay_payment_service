package vn.paytech.payment.common;

import java.util.Optional;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.security.ChannelAuthenticator;
import vn.paytech.payment.security.channel.DemowebAuthenticator;
import vn.paytech.payment.security.channel.EpointAuthenticator;
import vn.paytech.payment.security.channel.MypointAuthenticator;
import vn.paytech.payment.security.channel.NamvietAuthenticator;
import vn.paytech.payment.security.channel.NineplusAuthenticator;
import vn.paytech.payment.security.channel.VcmsAuthenticator;
import vn.paytech.payment.service.promotion.CorePromotion;
import vn.paytech.payment.service.promotion.EpointPromotion;
import vn.paytech.payment.service.promotion.NotAllowedPromotion;

public class ChannelConstants {

	public enum AuthenticatedChannel {

		EPOINT(EpointAuthenticator.class, EpointPromotion.class),
		MYPOINT(MypointAuthenticator.class, NotAllowedPromotion.class),
		NINEPLUS(NineplusAuthenticator.class, NotAllowedPromotion.class),
		DEMOWEB(DemowebAuthenticator.class, NotAllowedPromotion.class),
		NAMVIET(NamvietAuthenticator.class, NotAllowedPromotion.class),
		VCMS(VcmsAuthenticator.class, NotAllowedPromotion.class, null);

		private final Class<? extends ChannelAuthenticator> authenticatorClazz;
		private final Class<? extends CorePromotion> promotionClazz;
		private final String value;

		private AuthenticatedChannel(Class<? extends ChannelAuthenticator> authenticatorClazz,
				Class<? extends CorePromotion> promotionClazz) {
			this.authenticatorClazz = authenticatorClazz;
			this.promotionClazz = promotionClazz;
			this.value = this.name();
		}

		private AuthenticatedChannel(Class<? extends ChannelAuthenticator> authenticatorClazz,
				Class<? extends CorePromotion> promotionClazz, String value) {
			this.authenticatorClazz = authenticatorClazz;
			this.promotionClazz = promotionClazz;
			this.value = value;
		}

		public Class<? extends ChannelAuthenticator> getAuthenticatorClazz() {
			return Optional.ofNullable(authenticatorClazz)
					.orElseThrow(() -> new RestException(CommonCode.FEATURE_NOT_AVAILABLE));
		}

		public Class<? extends CorePromotion> getPromotionClazz() {
			return Optional.ofNullable(promotionClazz)
					.orElseThrow(() -> new RestException(CommonCode.FEATURE_NOT_AVAILABLE));
		}

		public String getValue() {
			return value;
		}

		public static AuthenticatedChannel getByName(String channel) {
			try {
				return AuthenticatedChannel.valueOf(channel);
			} catch (Exception e) {
				throw new RestException(CommonCode.REQUEST_INVALID, "Channel không hợp lệ.");
			}
		}

	}

}
