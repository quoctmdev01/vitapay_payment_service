package vn.paytech.payment.controller;

import java.util.Date;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.sleuth.Tracer;
import org.springframework.context.ApplicationContext;
import org.springframework.context.MessageSource;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.entity.Trace;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.filter.RequestContextHolder;
import vn.paytech.payment.io.Rest;
import vn.paytech.payment.service.InvoiceService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.TraceService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.WalletService;
import vn.paytech.payment.utils.Utils;

public class BaseController {
	static Logger log = LoggerFactory.getLogger(BaseController.class);

	@Autowired
	protected MessageSource msg;

	@Autowired
	protected Tracer tracer;

	@Autowired
	protected ObjectMapper mapper;

	@Autowired
	protected RestTemplate restTemplate;

	@Autowired
	TraceService traceService;

	@Autowired
	Environment env;

	@Autowired
	RestTemplate rest;

	@Value("${vitapay-wallet-service.emoney-user}")
	protected Long emoneyUserId;

	@Value("${vitapay-wallet-service.vitapay-user}")
	protected Long vitapayUserId;

	@Autowired
	protected ApplicationContext context;

	@Autowired
	protected PaymentService paymentService;

	@Autowired
	protected TransactionService transactionService;

	@Autowired
	protected OrderService orderService;

	@Autowired
	protected WalletService walletService;

	@Autowired
	protected InvoiceService invoiceService;

	public String requestBody;
	public Date requestTime;
	private Validator validator;
	private static final String TRACE_ID_HEADER_NAME = "X-B3-TraceId";

	public BaseController() {
		validator = Validation.buildDefaultValidatorFactory().getValidator();
	}

	protected ResponseEntity<?> response(ServiceResponseCode responseCode) throws JsonProcessingException {
		return response(responseCode.getCode(), msg(responseCode.getCode()), null);
	}

	protected ResponseEntity<?> response(Object data) throws JsonProcessingException {
		return response(CommonCode.OK.getCode(), data);
	}

	public String msg(String code) {
		return msg.getMessage(code, null, new Locale("vi"));
	}

	protected ResponseEntity<?> response(ServiceResponseCode responseCode, Object data) throws JsonProcessingException {
		return response(responseCode.getCode(), data);
	}

	protected ResponseEntity<?> response(String status, Object data) throws JsonProcessingException {
		Rest<?> rest = new Rest<>(status, "OK", data);
		HttpHeaders headers = new HttpHeaders();
		headers.add(TRACE_ID_HEADER_NAME, tracer.currentSpan().context().traceId());
		return new ResponseEntity<>(rest, headers, HttpStatus.OK);
	}

	protected ResponseEntity<Rest<?>> response(Rest<?> rest, HttpStatus status) {
		HttpHeaders headers = new HttpHeaders();
		headers.add(TRACE_ID_HEADER_NAME, tracer.currentSpan().context().traceId());
		return new ResponseEntity<>(rest, headers, status);
	}

	protected ResponseEntity<?> response(String status, String message, Object data) {
		log.debug("ResponseEntity: " + status + " [" + status + "]");
		Rest<?> rest = new Rest<>(status, message, data);
		HttpHeaders headers = new HttpHeaders();
		return new ResponseEntity<>(rest, headers, HttpStatus.OK);
	}

	private void saveTrace(Rest<?> rest, HttpHeaders headers) throws JsonProcessingException {
		String internalTraceId = tracer.currentSpan().context().traceId();
		String requestTraceId = getRequestTraceId();
		String requestChannel = getRequestChannel();
		String requestMethod = getRequestMethod();
		String requestContext = getRequestContext();
		String requestBody = this.requestBody;
		HttpHeaders requestHeaders = getRequestHeaders();
		if (Utils.isNotEmpty(internalTraceId) && Utils.isNotEmpty(requestTraceId) && Utils.isNotEmpty(requestChannel)) {
			Trace trace = new Trace(internalTraceId, requestTraceId, requestChannel);
			trace.setContext(requestContext);
			trace.setRequestMethod(requestMethod);
			trace.setRequestHeaders(mapper.writeValueAsString(requestHeaders));
			trace.setRequestBody(requestBody);
			trace.setResponseHeaders(mapper.writeValueAsString(headers));
			trace.setResponseBody(mapper.writeValueAsString(rest));
			traceService.save(trace);
		}

		else
			log.error("empty when saveTrace. internalTraceId: " + internalTraceId + ", requestTraceId: "
					+ requestTraceId + ", requestChannel: " + requestChannel);
	}

	public <T> void validateRequest(T t) throws JsonProcessingException {
		requestTime = new Date();
		Set<ConstraintViolation<T>> constraintViolations = validator.validate(t);
		if (constraintViolations.size() > 0) {
			// Validation failed, build error set and throw invalid input error
			throw new RestException(CommonCode.REQUEST_INVALID,
					constraintViolations.stream().map(c -> c.getMessage()).collect(Collectors.joining(", ")));
		}
	}
	
	public <T> T validateRequest(String data, Class<T> valueType) {
		T request = null;
		try {
			request = mapper.readValue(data, valueType);
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID);
		}
		Set<ConstraintViolation<T>> violations = validator.validate(request);
		if (!violations.isEmpty()) {
			throw new RestException(CommonCode.REQUEST_INVALID,
					violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining(", ")));
		}
		return request;
	}
	
	public <T> T validateRequest(String data, Class<T> valueType, Class<?>... validateGroups) {
		T request = null;
		try {
			request = mapper.readValue(data, valueType);
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID);
		}
		Set<ConstraintViolation<T>> violations = validator.validate(request, validateGroups);
		if (!violations.isEmpty()) {
			throw new RestException(CommonCode.REQUEST_INVALID,
					violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining(", ")));
		}
		return request;
	}

	protected String getRequestTraceId() {
		return RequestContextHolder.getContext().getRequestTraceId();
	}

	protected String getRequestChannel() {
		return RequestContextHolder.getContext().getRequestChannel();
	}

	protected String getRequestMethod() {
		return RequestContextHolder.getContext().getRequestMethod();
	}

	protected String getRequestContext() {
		return RequestContextHolder.getContext().getRequestContext();
	}

	protected HttpHeaders getRequestHeaders() {
		return RequestContextHolder.getContext().getRequestHeaders();
	}
}
