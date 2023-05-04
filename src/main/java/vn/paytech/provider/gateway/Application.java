package vn.paytech.provider.gateway;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;


import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;


import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.web.client.RestTemplate;


@SpringBootApplication(exclude= {UserDetailsServiceAutoConfiguration.class})
//@EnableFeignClients
@ComponentScan
@EnableJpaRepositories
@EnableAutoConfiguration
public class Application {
	
//	@Value("${redis.host}")
//    private String redisHost;
//
//    @Value("${redis.port}")
//    private int redisPort;

	public static void main(String[] args) {
		SpringApplication.run(Application.class, args);

	}
	

	@Bean
	public RestTemplate getRestTemplate() {
		return new RestTemplate();
	}

	
//	@Bean
//	JedisConnectionFactory jedisConnectionFactory() {
//	    RedisStandaloneConfiguration config = new RedisStandaloneConfiguration(redisHost, redisPort);
//	    //config.setPassword(RedisPassword.of("yourRedisPasswordIfAny"));
//	    return new JedisConnectionFactory(config);
//	}
//	
//
//	@Bean
//	@Primary
//	public RedisTemplate<String, Object> redisTemplate() {
//		RedisTemplate<String, Object> template = new RedisTemplate<String, Object>();
//		template.setConnectionFactory(jedisConnectionFactory());
//		return template;
//	}
}
