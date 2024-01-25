package vn.paytech.payment.security;

import org.apache.commons.codec.digest.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.utils.AssertUtil;

@Service
public class OrderRequestAuthenticatorService {

	private static final Logger logger = LoggerFactory.getLogger(OrderRequestAuthenticatorService.class);

	@Autowired
	private RedisTemplate<String, String> redisTemplate;

	@Value("${auth-key.secret-key}")
	private String secretKey;

	@Value("${auth-key.prefix}")
	private String keyPrefix;
	
	public void validateRequest(Order order, String orderKey) { 
		validateRequest(order.getId(), order.getChannel(), orderKey);
	}

	public void validateRequest(String orderId, String channel, String orderKey) {
		String cachedData = getCachedOrderKey(orderId);
		AssertUtil.isTrue(StringUtils.hasText(cachedData), CommonCode.SIGN_EXPIRED, "Đơn hàng đã hết hạn");
		try {
			String data = DigestUtils.md5Hex(orderId + channel + secretKey).toUpperCase();
			if (data.equals(orderKey) && data.equals(cachedData)) {
				return;
			}
		} catch (Exception e) {
			logger.error("Order key không hợp lệ.");
		}
		throw new RestException(CommonCode.SIGN_INVALID);
	}

	private String getCachedOrderKey(String orderId) {
		try {
			return redisTemplate.opsForValue().get(keyPrefix.concat(orderId));
		} catch (Exception e) {
			logger.error("Lỗi khi lấy cached order key từ redis.");
			logger.error(e.getMessage(), e);
		}
		return null;
	}

}
