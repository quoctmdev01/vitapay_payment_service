package vn.paytech.payment.filter;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.stream.Collectors;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.function.Function;
import org.springframework.cloud.sleuth.Tracer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.entity.Trace;
import vn.paytech.payment.io.Rest;
import vn.paytech.payment.service.TraceService;
import vn.paytech.payment.utils.Utils;

@Component
public class RequestFilter implements Filter {

	private static final String REQUEST_TRACE_ID_HEADER_NAME = "Request-TraceId";
	private static final String INTERNAL_TRACE_ID_HEADER_NAME = "X-B3-TraceId";

	private static Logger log = LoggerFactory.getLogger(RequestFilter.class);

//	@Autowired
	private final TraceService traceService;

//	@Autowired
	private final Tracer tracer;

//	@Autowired
	private final ObjectMapper mapper;

	public RequestFilter(TraceService traceService, Tracer tracer, ObjectMapper mapper) {
		this.tracer = tracer;
		this.mapper = mapper;
		this.traceService = traceService;
	}

	@Override
	public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
			throws IOException, ServletException {
		HttpServletRequest request = (HttpServletRequest) servletRequest;
		HttpServletResponse response = ((HttpServletResponse) servletResponse);

		// cache req & res
		ContentCachingRequestWrapper req = new ContentCachingRequestWrapper(request);
		ContentCachingResponseWrapper resp = new ContentCachingResponseWrapper(response);

//		RequestContext context = RequestContextHolder.getContext();

		String traceId = request.getHeader("traceId");
		boolean traceIdNotEmpty = Utils.isNotEmpty(traceId);
		String channel = request.getHeader("channel");
		boolean channelNotEmpty = Utils.isNotEmpty(channel);
		String saveTraceReq = request.getHeader("saveTrace");

		boolean saveTrace = true;
		if (Utils.isNotEmpty(saveTraceReq)) {
			saveTrace = Boolean.parseBoolean(saveTraceReq);
		}

//		context.setRequestTraceId(traceId);
//		context.setRequestChannel(channel);
//		context.setRequestMethod(request.getMethod());
//		context.setRequestContext(request.getRequestURI());
//		context.setRequestHeaders(requestHeaders);

		if (traceIdNotEmpty && channelNotEmpty && saveTrace) {
			response.addHeader(REQUEST_TRACE_ID_HEADER_NAME, traceId);
			if (traceService.existsByRequestTraceIdAndRequestChannel(traceId, channel)) {
				Rest<?> rest = new Rest<Void>(CommonCode.CONFLICT.getCode(), "traceId Conflict");
				byte[] responseToSend = restResponseBytes(rest);
				response.setHeader("Content-Type", "application/json");
				response.addHeader(INTERNAL_TRACE_ID_HEADER_NAME, tracer.currentSpan().context().traceId());
				response.getOutputStream().write(responseToSend);

				return;
			}
		}

		log.info("[REQUEST] URL    : {}", request.getRequestURL());
		log.info("[REQUEST] Ip     : {}", request.getRemoteAddr());
		log.info("[REQUEST] Method : {}", request.getMethod());
		log.info("[REQUEST] Headers: ");
		Enumeration<String> headerNames = request.getHeaderNames();
		while (headerNames.hasMoreElements()) {
			String headerName = headerNames.nextElement();
			log.info("[REQUEST Header] {} : {}", headerName, request.getHeader(headerName));
		}

		filterChain.doFilter(req, resp);

		// Get Cache
		byte[] requestBody = req.getContentAsByteArray();
		byte[] responseBody = resp.getContentAsByteArray();

		resp.copyBodyToResponse();

		if (traceIdNotEmpty && channelNotEmpty) {
			Enumeration<String> requestHeaderNames = request.getHeaderNames();
			HttpHeaders requestHeaders = new HttpHeaders();

			if (requestHeaderNames != null) {
				while (requestHeaderNames.hasMoreElements()) {
					String requestHeaderName = requestHeaderNames.nextElement();
					requestHeaders.add(requestHeaderName, request.getHeader(requestHeaderName));
				}
			}

			Trace trace = new Trace(tracer.currentSpan().context().traceId(), traceId, channel);
			trace.setContext(request.getRequestURI());
			trace.setRequestMethod(request.getMethod());
			trace.setRequestHeaders(mapper.writeValueAsString(requestHeaders));
			trace.setRequestBody(new String(requestBody, StandardCharsets.UTF_8));

			Collection<String> responseHeaderNames = resp.getHeaderNames();
			HttpHeaders responseHeaders = new HttpHeaders();
			for (String responseHeaderName : responseHeaderNames) {
				responseHeaders.add(responseHeaderName, resp.getHeader(responseHeaderName));
			}

			trace.setResponseHeaders(mapper.writeValueAsString(responseHeaders));
			trace.setResponseBody(new String(responseBody, StandardCharsets.UTF_8));
			if (saveTrace) {
				traceService.save(trace);
			}
		}

		// remove all for save memory
//		RequestContextHolder.removeUserContext();
//		context.removeRequestTraceId();
//		context.removeRequestChannel();
//		context.removeRequestMethod();
//		context.removeRequestContext();
//		context.removeRequestHeaders();
	}

	private byte[] restResponseBytes(Rest rest) throws IOException {
		String serialized = mapper.writeValueAsString(rest);
		return serialized.getBytes();
	}

	private String getRequestBody(HttpServletRequest request) {
		StringBuffer jb = new StringBuffer();
		String line = null;
		try {
			BufferedReader reader = request.getReader();
			while ((line = reader.readLine()) != null)
				jb.append(line);
		} catch (Exception e) {
			/* report an error */
		}
		return line;
	}
}
