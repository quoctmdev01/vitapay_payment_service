package vn.paytech.payment.service;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;

@Service
@Configuration
public class I18nService {
	static Logger log = LoggerFactory.getLogger(I18nService.class);

	@Autowired
	protected MessageSource msg;

	public String msg(String code) {
		try {
			return msg.getMessage(code, null, new Locale("vi"));
		} catch (Exception e) {
			log.error(e.getMessage(), e);
			return "Hệ thống đang bận vui lòng thử lại sau";
		}
	}

	public String msg(String code, Object param) {
		try {
			return msg.getMessage(code, new String[] { param.toString() }, new Locale("vi"));
		} catch (Exception e) {
			return code + " " + param;
		}
	}

	public String msg(String code, Object[] params) {
		try {
			return msg.getMessage(code, params, new Locale("vi"));
		} catch (Exception e) {
			return "Hệ thống đang bận vui lòng thử lại sau";
		}
	}
}