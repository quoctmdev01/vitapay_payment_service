package vn.paytech.payment.controller;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;

//import org.springframework.security.oauth2.common.exceptions.InvalidGrantException;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

import com.fasterxml.jackson.core.JsonProcessingException;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.exception.AccessDeniedException;
import vn.paytech.payment.exception.InvalidDataException;
import vn.paytech.payment.exception.InvalidKeyException;
import vn.paytech.payment.exception.NotFoundException;
import vn.paytech.payment.exception.NotFoundInvoiceException;
import vn.paytech.payment.exception.NotFoundOrderException;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.SaveDataException;
import vn.paytech.payment.io.Rest;
import vn.paytech.payment.service.I18nService;

@ControllerAdvice
@RestController
public class ExceptionController extends BaseController {

	private static final Logger log = LoggerFactory.getLogger(ExceptionController.class);

	@Autowired
	I18nService i18n;

	@ExceptionHandler(SaveDataException.class)
	public final ResponseEntity<Rest<?>> handleException(SaveDataException ex, WebRequest request) {
		log.error(ex.getMessage(), ex);
//        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ex.getMessage());
		Rest<?> rest = new Rest<>(CommonCode.SYSTEM_ERROR.getCode(), ex.getMessage());
		return response(rest, HttpStatus.OK);
	}

	@ResponseStatus(HttpStatus.BAD_REQUEST)
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public final ResponseEntity<Rest<?>> handleValidationExceptionsOld(MethodArgumentNotValidException ex)
			throws JsonProcessingException {
//	    Map<String, String> errors = new HashMap<>();
//	    ex.getBindingResult().getAllErrors().forEach((error) -> {
//	        String fieldName = ((FieldError) error).getField();
//	        String errorMessage = error.getDefaultMessage();
//	        errors.put(fieldName, errorMessage);
//	    });
//		return errors;
		Rest<?> rest = new Rest<>(CommonCode.REQUEST_INVALID.getCode(),
				ex.getBindingResult().getAllErrors().get(0).getDefaultMessage());
		return response(rest, HttpStatus.OK);
	}

	@ResponseStatus(HttpStatus.BAD_REQUEST)
	@ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
	public ResponseEntity<Rest<?>> handleValidationExceptions(
			org.springframework.web.bind.MethodArgumentNotValidException ex) {
//        Map<String, String> errors = new HashMap<>();
//        ex.getBindingResult().getAllErrors().forEach((error) -> {
//            String fieldName = ((FieldError) error).getField();
//            String errorMessage = error.getDefaultMessage();
//            errors.put(fieldName, errorMessage);
//        });

		Rest<?> rest = new Rest<>(CommonCode.REQUEST_INVALID.getCode(),
				ex.getBindingResult().getAllErrors().get(0).getDefaultMessage());

		return response(rest, HttpStatus.BAD_REQUEST);
	}

	@ResponseStatus(HttpStatus.BAD_REQUEST)
	@ExceptionHandler(ConstraintViolationException.class)
	public final ResponseEntity<Rest<?>> handleConstraintViolationExceptions(ConstraintViolationException ex)
			throws JsonProcessingException {
		try {
			List<String> messages = ex.getConstraintViolations().stream().map(ConstraintViolation::getMessage)
					.collect(Collectors.toList());
			Rest<?> rest = new Rest<>(CommonCode.REQUEST_INVALID.getCode(), messages.get(0));
			return response(rest, HttpStatus.OK);
		} catch (Exception e) {
			Rest<?> rest = new Rest<>(CommonCode.REQUEST_INVALID.getCode(), Arrays.asList(ex.getMessage()).get(0));
			return response(rest, HttpStatus.OK);
		}
	}

//	@ResponseStatus(HttpStatus.BAD_REQUEST)
//	@ExceptionHandler(DataIntegrityViolationException.class)
//	public final ResponseEntity<Rest<?>> handleDataIntegrityViolationException(
//			DataIntegrityViolationException ex) {
//		Rest<?> rest = new Rest<>(CommonCode.REQUEST_INVALID.getCode(), ex.getMessage());
//		return response(rest, HttpStatus.OK);
//	}

//	@ResponseStatus(HttpStatus.BAD_REQUEST)
//	@ExceptionHandler(ConstraintViolationException.class)
//	public final ResponseEntity<Rest<?>> handleConstraintViolationException(
//			ConstraintViolationException ex) {
//		Rest<?> rest = new Rest<>(CommonCode.REQUEST_INVALID.getCode(), ex.getMessage());
//		return response(rest, HttpStatus.OK);
//	}

	@ResponseStatus(HttpStatus.OK)
	@ExceptionHandler(IllegalArgumentException.class)
	public final ResponseEntity<Rest<?>> handleIllegalArgumentException(Exception ex, WebRequest request)
			throws IOException {
		ex.printStackTrace();
		Rest<?> rest = new Rest<>(CommonCode.REQUEST_INVALID.getCode(), ex.getMessage());
		return response(rest, HttpStatus.OK);
	}

	@ResponseStatus(HttpStatus.OK)
	@ExceptionHandler(value = { HttpMessageNotReadableException.class, HttpRequestMethodNotSupportedException.class })
	public final ResponseEntity<Rest<?>> handleInvalidRequestException(Exception ex) {
		Rest<?> rest = new Rest<>(CommonCode.REQUEST_INVALID.getCode(), i18n.msg(CommonCode.REQUEST_INVALID.getCode()));
		return response(rest, HttpStatus.OK);
	}

	@ResponseStatus(HttpStatus.OK)
	@ExceptionHandler(NotFoundException.class)
	public final ResponseEntity<Rest<?>> notFoundException(Exception ex, WebRequest request) throws IOException {
		ex.printStackTrace();
		Rest<?> rest = new Rest<>(CommonCode.NOT_FOUND.getCode(), ex.getMessage());
		return response(rest, HttpStatus.OK);
	}

	@ResponseStatus(HttpStatus.CONFLICT)
	@ExceptionHandler(NotFoundInvoiceException.class)
	public final ResponseEntity<Rest<?>> notFoundInvoiceException(Exception ex, WebRequest request) throws IOException {
		ex.printStackTrace();
		Rest<?> rest = new Rest<>(CommonCode.CONFLICT.getCode(), ex.getMessage());
		return response(rest, HttpStatus.OK);
	}

	@ResponseStatus(HttpStatus.CONFLICT)
	@ExceptionHandler(NotFoundOrderException.class)
	public final ResponseEntity<Rest<?>> notFoundOrderException(Exception ex, WebRequest request) throws IOException {
		ex.printStackTrace();
		Rest<?> rest = new Rest<>(OrderCode.ORDER_NOT_FOUND.getCode(), i18n.msg(OrderCode.ORDER_NOT_FOUND.getCode()));
		return response(rest, HttpStatus.OK);
	}

	@ResponseStatus(HttpStatus.OK)
	@ExceptionHandler(AccessDeniedException.class)
	public final ResponseEntity<Rest<?>> access(Exception ex, WebRequest request) throws IOException {
		ex.printStackTrace();
		Rest<?> rest = new Rest<>(CommonCode.ACCESS_DENY.getCode(), i18n.msg(CommonCode.ACCESS_DENY.getCode()));
		return response(rest, HttpStatus.OK);
	}

//	@ResponseStatus(HttpStatus.BAD_REQUEST)
//	@ExceptionHandler(UserNotConfirmedException.class)
//	public final ResponseEntity<Rest<?>> userNotConfirmed(Exception ex, WebRequest request) throws IOException {
//		ex.printStackTrace();
//		Rest<?> rest = new Rest<>(UserCode.NOT_ACTIVE.getCode(), ex.getMessage());
//		return response(rest, HttpStatus.OK);
//	}
//	@ResponseStatus(HttpStatus.PAYMENT_REQUIRED)
//	@ExceptionHandler(NotEnoughBalanceException.class)
//	public final ResponseEntity<Rest<?>> balance(Exception ex, WebRequest request) throws IOException {
//		ex.printStackTrace();
//		Rest<?> rest = new Rest<>(WalletCode.NOT_ENOUGHT_BALANCE.getCode(), ex.getMessage());
//		return response(rest, HttpStatus.OK);
//	}
	@ResponseStatus(HttpStatus.NOT_ACCEPTABLE)
	@ExceptionHandler(InvalidKeyException.class)
	public final ResponseEntity<Rest<?>> DataException(Exception ex, WebRequest request) throws IOException {
		ex.printStackTrace();
		Rest<?> rest = new Rest<>(CommonCode.SIGN_INVALID.getCode(), ex.getMessage());
		return response(rest, HttpStatus.NOT_ACCEPTABLE);
	}

//	@ResponseStatus(HttpStatus.CONFLICT)
//	@ExceptionHandler(ExistedPhoneException.class)
//	public final ResponseEntity<Rest<?>> existedCodeException(Exception ex, WebRequest request) throws IOException {
//		ex.printStackTrace();
//		Rest<?> rest = new Rest<>(CommonCode.CONFLICT.getCode(), ex.getMessage());
//		return response(rest, HttpStatus.OK);
//	}
//	
//	@ResponseStatus(HttpStatus.CONFLICT)
//	@ExceptionHandler(ExistedEmailException.class)
//	public final ResponseEntity<Rest<?>> existedEmailException(Exception ex, WebRequest request) throws IOException {
//		ex.printStackTrace();
//		Rest<?> rest = new Rest<>(CommonCode.CONFLICT.getCode(), ex.getMessage());
//		return response(rest, HttpStatus.OK);
//	}
//
//	@ResponseStatus(HttpStatus.CONFLICT)
//	@ExceptionHandler(ExistedDataException.class)
//	public final ResponseEntity<Rest<?>> existedDataException(Exception ex, WebRequest request) throws IOException {
//		ex.printStackTrace();
//		Rest<?> rest = new Rest<>(CommonCode.CONFLICT.getCode(), ex.getMessage());
//		return response(rest, HttpStatus.OK);
//	}
//
//	@ResponseStatus(HttpStatus.CONFLICT)
//	@ExceptionHandler(ExistedNameException.class)
//	public final ResponseEntity<Rest<?>> duplicateDataException(Exception ex, WebRequest request) throws IOException {
//		ex.printStackTrace();
//		Rest<?> rest = new Rest<>(CommonCode.CONFLICT.getCode(), ex.getMessage());
//		return response(rest, HttpStatus.OK);
//	}
	@ResponseStatus(HttpStatus.CONFLICT)
	@ExceptionHandler(InvalidDataException.class)
	public final ResponseEntity<Rest<?>> invalidDataException(Exception ex, WebRequest request) throws IOException {
		ex.printStackTrace();
		Rest<?> rest = new Rest<>(CommonCode.CONFLICT.getCode(), ex.getMessage());
		return response(rest, HttpStatus.OK);
	}
//	@ResponseStatus(HttpStatus.CONFLICT)
//	@ExceptionHandler(UserNotVerifyException.class)
//	public final ResponseEntity<Rest<?>> userNotVerifyException(Exception ex, WebRequest request) throws IOException {
//		ex.printStackTrace();
//		Rest<?> rest = new Rest<>(CommonCode.CONFLICT.getCode(), ex.getMessage());
//		return response(rest, HttpStatus.OK);
//	}

	@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
	@ExceptionHandler(Exception.class)
	public final ResponseEntity<Rest<?>> handleUnknown(Exception ex, WebRequest request) throws IOException {
		log.error(ex.getMessage(), ex);

		if (StringUtils.containsIgnoreCase(ExceptionUtils.getRootCauseMessage(ex), "Broken pipe")) {
			return null; // socket is closed, cannot return any response
		} else {
			Rest<?> rest = new Rest<>(CommonCode.SYSTEM_ERROR.getCode(), i18n.msg(CommonCode.SYSTEM_ERROR.getCode()));
			return response(rest, HttpStatus.OK);
		}
	}

	@ExceptionHandler(RestException.class)
	public final ResponseEntity<Rest<?>> handleRestException(RestException ex, WebRequest request) throws IOException {
		ex.printStackTrace();
		Rest<?> rest = new Rest<>(ex.getStatus(),
				org.springframework.util.StringUtils.hasText(ex.getMessage()) ? ex.getMessage()
						: i18n.msg(ex.getStatus()),
				ex.getData());
		return new ResponseEntity<>(rest, HttpStatus.OK);
	}

	@ResponseStatus(HttpStatus.NOT_FOUND)
	@ExceptionHandler(NoSuchElementException.class)
	public final ResponseEntity<Rest<?>> notFound(Exception ex, WebRequest request) throws IOException {
		log.error(ex.getMessage(), ex);
		Rest<?> rest = new Rest<>(CommonCode.NOT_FOUND.getCode(), i18n.msg(CommonCode.NOT_FOUND.getCode()));
		return response(rest, HttpStatus.OK);
	}

	@ResponseStatus(HttpStatus.NOT_FOUND)
	@ExceptionHandler(MissingRequestHeaderException.class)
	public final ResponseEntity<Rest<?>> handleMissingRequestHeaderException(MissingRequestHeaderException ex,
			WebRequest request) throws IOException {
		ex.printStackTrace();

		Rest<?> rest = new Rest<>(CommonCode.NOT_FOUND.getCode(), ex.getMessage());
		return response(rest, HttpStatus.OK);
	}

//	@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
//	@ExceptionHandler(InvalidGrantException.class)
//	public final ResponseEntity<Rest<?>> handleUnknownRuntime(Exception ex, WebRequest request) throws IOException {
//		ex.printStackTrace();
//		Rest<?> rest = new Rest<>(CommonCode.ACCESS_DENY.getCode(), i18n.msg(CommonCode.ACCESS_DENY.getCode()));
//		return response(rest, HttpStatus.OK);
//	}
}
