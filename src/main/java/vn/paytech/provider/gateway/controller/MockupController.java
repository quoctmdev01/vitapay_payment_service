package vn.paytech.provider.gateway.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.JsonProcessingException;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.URI;

@RestController
@RequestMapping(URI.PROVIDER_GW + URI.API)
@Slf4j
public class MockupController extends BaseController {
	@CrossOrigin(origins = "*")
	@RequestMapping(value = URI.MOCKUP + "/wait-60s", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity mockup60s() throws JsonProcessingException, InterruptedException {
		Thread.sleep(60000);
		return response("test");
	}
	
	@CrossOrigin(origins = "*")
	@RequestMapping(value = URI.MOCKUP + "/wait-120s", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity mockup120s() throws JsonProcessingException, InterruptedException {
		Thread.sleep(120000);
		return response("test");
	}
	
	@CrossOrigin(origins = "*")
	@RequestMapping(value = URI.MOCKUP + "/test", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity mockupTest() throws JsonProcessingException, InterruptedException {
		return response("test");
	}
}
