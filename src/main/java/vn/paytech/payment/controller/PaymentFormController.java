package vn.paytech.payment.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import vn.paytech.payment.common.URI;
import vn.paytech.payment.service.PaymentFormService;

@RestController
@RequestMapping(value = URI.PAYMENT_SERVICE + URI.API + URI.V1 + "/html-form")
public class PaymentFormController extends BaseController {

	@Autowired
	private PaymentFormService paymentFormService;

	@CrossOrigin(origins = "*")
	@GetMapping(value = "/{id}")
	@ResponseBody
	public ResponseEntity<?> getHtmlNapas(@PathVariable(name = "id") String id) throws Exception {
		return response(paymentFormService.getById(id));
	}

}
