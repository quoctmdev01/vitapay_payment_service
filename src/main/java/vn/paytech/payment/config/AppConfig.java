package vn.paytech.payment.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.cloud.sleuth.Tracer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import com.fasterxml.jackson.databind.ObjectMapper;

import vn.paytech.payment.common.URI;
import vn.paytech.payment.filter.RequestFilter;
import vn.paytech.payment.service.TraceService;

@Configuration
public class AppConfig {
	
	private final TraceService traceService;
    private final Tracer tracer;
    private final ObjectMapper objectMapper;

    public AppConfig(TraceService traceService, Tracer tracer, ObjectMapper objectMapper) {
        this.traceService = traceService;
        this.tracer = tracer;
        this.objectMapper = objectMapper;
    }

	@Bean
    public FilterRegistrationBean<RequestFilter> myFilter() {
        FilterRegistrationBean<RequestFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new RequestFilter(traceService, tracer, objectMapper));
        registration.addUrlPatterns(
        		URI.PAYMENT_SERVICE + "/*",
        		URI.TRANSACTION_SERVICE + "/*",
        		URI.ORDER_SERVICE + "/*"
        		);
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
