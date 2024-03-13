package vn.paytech.payment.utils;

import java.util.Collection;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.Nullable;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.exception.RestException;

public class AssertUtil {

	private static final Logger logger = LoggerFactory.getLogger(AssertUtil.class);

	private static final ServiceResponseCode DEFAULT_RESPONSE_CODE = CommonCode.REQUEST_INVALID;

	public static void notNull(@Nullable Object object) {
		notNull(object, DEFAULT_RESPONSE_CODE, null);
	}

	public static void notNull(@Nullable Object object, String message) {
		notNull(object, DEFAULT_RESPONSE_CODE, message);
	}

	public static void notNull(@Nullable Object object, ServiceResponseCode responseCode) {
		notNull(object, responseCode, null);
	}

	public static void notNull(@Nullable Object object, ServiceResponseCode responseCode, String message) {
		if (object == null) {
			logger.error("Validation failed, responseCode : {}, message : {}", responseCode.getName(), message);
			throw new RestException(responseCode, message);
		}
	}

	public static void isTrue(boolean expression) {
		isTrue(expression, DEFAULT_RESPONSE_CODE, null);
	}
	
	public static void isTrue(boolean expression, RestException throwable) {
		if (!expression) {
			logger.error(throwable.getMessage(), throwable);
			throw throwable;
		}
	}

	public static void isTrue(boolean expression, String message) {
		isTrue(expression, DEFAULT_RESPONSE_CODE, message);
	}

	public static void isTrue(boolean expression, ServiceResponseCode responseCode) {
		isTrue(expression, responseCode, null);
	}

	public static void isTrue(boolean expression, ServiceResponseCode responseCode, String message) {
		if (!expression) {
			logger.error("Validation failed, responseCode : {}, message : {}", responseCode.getName(), message);
			throw new RestException(responseCode, message);
		}
	}
	
	public static void notEmpty(@Nullable Collection<?> collection) {
		notEmpty(collection, DEFAULT_RESPONSE_CODE, null);
	}

	public static void notEmpty(@Nullable Collection<?> collection, String message) {
		notEmpty(collection, DEFAULT_RESPONSE_CODE, message);
	}

	public static void notEmpty(@Nullable Collection<?> collection, ServiceResponseCode responseCode) {
		notEmpty(collection, responseCode, null);
	}

	public static void notEmpty(@Nullable Collection<?> collection, ServiceResponseCode responseCode, String message) {
		if (CollectionUtils.isEmpty(collection)) {
			logger.error("Validation failed, responseCode : {}, message : {}", responseCode.getName(), message);
			throw new RestException(responseCode, message);
		}
	}

	public static void hasText(@Nullable String text) {
		hasText(text, DEFAULT_RESPONSE_CODE, null);
	}

	public static void hasText(@Nullable String text, String message) {
		hasText(text, DEFAULT_RESPONSE_CODE, message);
	}

	public static void hasText(@Nullable String text, ServiceResponseCode responseCode) {
		hasText(text, responseCode, null);
	}

	public static void hasText(@Nullable String text, ServiceResponseCode responseCode, String message) {
		if (!StringUtils.hasText(text)) {
			logger.error("Validation failed, responseCode : {}, message : {}", responseCode.getName(), message);
			throw new RestException(responseCode, message);
		}
	}

}
