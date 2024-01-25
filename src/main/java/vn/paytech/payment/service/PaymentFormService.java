package vn.paytech.payment.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class PaymentFormService {

	@Autowired
	private RedisTemplate<String, String> redisTemplate;

	public String getById(String id) {
		return redisTemplate.opsForValue().get(id);
	}

}
