package vn.paytech.payment.core.common;

import java.util.function.Function;

import javax.annotation.PostConstruct;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.vavr.control.Try;
import vn.paytech.payment.core.payment_method.Card;
import vn.paytech.payment.core.payment_method.mixin.CardMixIn;

@Service
public class MixInMapper implements Function<Object, String>{

	protected ObjectMapper loggingMapper;

	@PostConstruct
	void init() {
		loggingMapper = new ObjectMapper();
		loggingMapper.addMixIn(Card.class, CardMixIn.class);
		loggingMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
	}
	
	@Override
	public String apply(Object input) {
		return Try.of(() -> loggingMapper.writeValueAsString(input)).getOrElse("#ERROR");
	}
	
	
	
}
