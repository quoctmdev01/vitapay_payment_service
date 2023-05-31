package vn.paytech.provider.gateway.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@Scope("prototype")
public class BaseServiceClient {
	protected final Environment env;
	protected final ObjectMapper mapper;
	protected final RestTemplate restTemplate;
	
	@Value("${emoney.api.baseUrl}")
	protected String emoneyBaseUrl;
	
	@Value("${emoney.api.accountId}")
	protected String emoneyAccountId;
	
	@Value("${emoney.api.secretKey}")
	protected String emoneySecretKey;
	
	@Value("${emoney.api.partnerId}")
	protected String emoneyPartnerId;

	public BaseServiceClient(RestTemplate restTemplate, Environment env, ObjectMapper mapper) {
		this.restTemplate	 = restTemplate;
    	this.env			 = env;
    	this.mapper 		 = mapper;
	}
}
