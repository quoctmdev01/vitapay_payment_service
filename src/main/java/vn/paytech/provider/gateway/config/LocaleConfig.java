package vn.paytech.provider.gateway.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;

@Configuration
public class LocaleConfig {
	private static final Logger log = LoggerFactory.getLogger(LocaleConfig.class);
	
	@Bean
	public MessageSource messageSource() {
	    ReloadableResourceBundleMessageSource msg = new ReloadableResourceBundleMessageSource();
	    msg.setBasename("classpath:messages");
	    msg.addBasenames("classpath:common");
	    msg.setDefaultEncoding("UTF-8");
	    return msg;
	}
}
