package vn.paytech.provider.gateway.controller;

import java.util.Date;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;

import org.json.JSONException;
import org.json.JSONObject;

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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.provider.gateway.common.JCode;
import vn.paytech.provider.gateway.common.URI;
import vn.paytech.provider.gateway.common.JCode.CLAZZ;
import vn.paytech.provider.gateway.common.JCode.CommonCode;
import vn.paytech.provider.gateway.common.JCode.MerchantCode;
import vn.paytech.provider.gateway.common.JCode.OrderCode;
import vn.paytech.provider.gateway.common.JCode.ProviderCode;
import vn.paytech.provider.gateway.entity.Trace;
import vn.paytech.provider.gateway.filter.RequestContextHolder;
import vn.paytech.provider.gateway.io.Rest;
import vn.paytech.provider.gateway.service.InvoiceService;
import vn.paytech.provider.gateway.service.OrderService;
import vn.paytech.provider.gateway.service.PaymentService;
import vn.paytech.provider.gateway.service.TraceService;
import vn.paytech.provider.gateway.service.TransactionService;
import vn.paytech.provider.gateway.service.WalletService;
import vn.paytech.provider.gateway.utils.Utils;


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
	
	protected ResponseEntity response(Object data) throws JsonProcessingException {
		if (data instanceof CommonCode) {
			String code = CommonCode.valueOf(data.toString()).code;
			return response(code, msg(code));
		} else if (data instanceof MerchantCode) {
			String code = MerchantCode.valueOf(data.toString()).code;
			return response(code, msg(code));
		} else if (data instanceof OrderCode) {
			String code = OrderCode.valueOf(data.toString()).code;
			return response(code, msg(code));
		} else if (data instanceof ProviderCode) {
			String code = ProviderCode.valueOf(data.toString()).code;
			return response(code, msg(code));
		} else {
			return response(JCode.SUCCESS, data);
		}
	}
	
	public String msg(String code) {
		return msg.getMessage(code, null, new Locale("vi"));
	}
	
	protected ResponseEntity response(String status,  Object data) throws JsonProcessingException {
		Rest rest = new Rest(status, "OK");
		rest.setData(data);
		HttpHeaders headers = new HttpHeaders();
		headers.add(TRACE_ID_HEADER_NAME, tracer.currentSpan().context().traceId());
		
//		try {
//			saveTrace(rest, headers);
//		} catch (JsonProcessingException e) {
//			log.error(e.getMessage(), e);
//		}
		return new ResponseEntity(rest, headers, HttpStatus.OK);
	}
	
	protected ResponseEntity<Rest> response(Rest rest, HttpStatus status) {
		HttpHeaders headers = new HttpHeaders();
		headers.add(TRACE_ID_HEADER_NAME, tracer.currentSpan().context().traceId());
//		try {
//			saveTrace(rest, headers);
//		} catch (JsonProcessingException e) {
//			log.error(e.getMessage(), e);
//		}
		return new ResponseEntity<>(rest, headers, status);
	}
	
	protected ResponseEntity response(String status, String message, Object data) {
		log.debug("ResponseEntity: " + status + " [" + status + "]");
		Rest rest = new Rest(status, message);
		rest.setData(data);
		HttpHeaders headers = new HttpHeaders();
		return new ResponseEntity(rest, headers, HttpStatus.OK);
	}
	
	private void saveTrace(Rest rest, HttpHeaders headers) throws JsonProcessingException {
		String internalTraceId = tracer.currentSpan().context().traceId();
		String requestTraceId = getRequestTraceId();
		String requestChannel = getRequestChannel();
		String requestMethod = getRequestMethod();
		String requestContext = getRequestContext();
		String requestBody = this.requestBody;
		HttpHeaders requestHeaders = getRequestHeaders();
		if(Utils.isNotEmpty(internalTraceId) && Utils.isNotEmpty(requestTraceId) && Utils.isNotEmpty(requestChannel)) {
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
			log.error("empty when saveTrace. internalTraceId: " + internalTraceId + ", requestTraceId: " + requestTraceId + ", requestChannel: " + requestChannel);
	}
	
	public <T> void validateRequest(T t) throws JsonProcessingException {
		requestTime = new Date();
		Set<ConstraintViolation<T>> constraintViolations = validator.validate(t);
		if (constraintViolations.size() > 0) {
			// Validation failed, build error set and throw invalid input error
			Set<String> errors = constraintViolations.stream().map(c -> c.getMessage()).collect(Collectors.toSet());
			String error = "";
			for (String e : errors) {
				error = error + msg(e) + ".";
			}
			throw new IllegalArgumentException(error);
		}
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
