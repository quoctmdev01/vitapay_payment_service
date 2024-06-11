package vn.paytech.payment.service.promotion;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.PromotionCode;
import vn.paytech.payment.common.JConstants.Algorithm;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.ResponseWrapper;
import vn.paytech.payment.io.promotion.DataEVoucherApprove;
import vn.paytech.payment.io.promotion.DataEVoucherCheck;
import vn.paytech.payment.io.promotion.DataEVoucherCheckAndLock;
import vn.paytech.payment.io.promotion.DataEVoucherGetPromotionByCode;
import vn.paytech.payment.io.promotion.DataEVoucherRevert;
import vn.paytech.payment.io.promotion.EVoucherApproveResponse;
import vn.paytech.payment.io.promotion.EVoucherCheckAndLockResponse;
import vn.paytech.payment.io.promotion.EVoucherCheckPromotionResponse;
import vn.paytech.payment.io.promotion.EVoucherGetPromotionByCodeResponse;
import vn.paytech.payment.io.promotion.EVoucherRevertResponse;
import vn.paytech.payment.io.promotion.EVoucherUnlockResponse;
import vn.paytech.payment.io.promotion.PromotionVO;
import vn.paytech.payment.io.promotion.VoucherApplicable;
import vn.paytech.payment.utils.SecurityUtils;
import vn.paytech.payment.utils.Utils;

@Component
@Scope("prototype")
public class EpointPromotion extends CorePromotion {
	
	static Logger log = LoggerFactory.getLogger(EpointPromotion.class);
	
	@Value("${epoint.evoucher.partnerCode}")
	private String partnerCode;
	
	@Value("${epoint.evoucher.privateKey}")
	private String privKey;
	
	@Value("${epoint.evoucher.publicKey}")
	private String pubKey;
	
	/**
	 * dev: 	http://172.16.1.203:9010
	 * fake:	http://localhost:9955
	 */
	@Value("${epoint.evoucher.baseUrl:http://localhost:8002}")
	private String baseUrl;
		
	@Value("${epoint.evoucher.token:123123}")
	private String token;
	
	/**
	 * prod|dev: 	"/voucher-api/v1.0/partner/get-by-codes"
	 * fake: 		"/wallet-api/v1/promotion/check-fake" 
	 */
	@Value("${epoint.evoucher.path.EVOUCHER_PATH_GET_BY_CODE:/v1/fake/promotion/check-fake}")
	private String EVOUCHER_PATH_GET_BY_CODE;
	
	@Value("${epoint.evoucher.path.EVOUCHER_PATH_CHECK:/v1/fake/promotion/check-fake}")
	private String EVOUCHER_PATH_CHECK;
	
	/**
	 * prod|dev:	"/voucher-api/v1.0/voucher/check-and-lock"
	 * fake:		"/wallet-api/v1/promotion/check-and-lock-fake" 
	 */
	@Value("${epoint.evoucher.path.EVOUCHER_PATH_CHECK_AND_LOCK:/v1/fake/promotion/check-and-lock-fake}")
	private String EVOUCHER_PATH_CHECK_AND_LOCK;
	
	/**
	 * prod|dev:	"/voucher-api/v1.0/voucher/consume"
	 * fake:		"/wallet-api/v1/promotion/approve-fake" 
	 */
	@Value("${epoint.evoucher.path.EVOUCHER_PATH_APPROVE:/v1/fake/promotion/approve-fake}")
	private String EVOUCHER_PATH_APPROVE;
	
	/**
	 * prod|dev:	"/voucher-api/v1.0/partner/unlock"
	 * fake:		 
	 */
	@Value("${epoint.evoucher.path.EVOUCHER_PATH_UNLOCK:/voucher-api/v1.0/partner/unlock}")
	private String EVOUCHER_PATH_UNLOCK;
	
	/**
	 * prod|dev:	"/voucher-api/v1.0/partner/revert"
	 * fake:		 
	 */
	@Value("${epoint.evoucher.path.EVOUCHER_PATH_REVERT:/voucher-api/v1.0/partner/revert}")
	private String EVOUCHER_PATH_REVERT;

	@Override
	public long calculatePromotionAmount() {
		return Optional.ofNullable(promotions).map(promotions -> promotions.stream().mapToLong(PromotionVO::getAmount).sum()).orElse(0l);
	}
	
	@Override
	public void check() throws IOException, GeneralSecurityException {
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("codes", bean.getPromotions().stream()
			    .map(PromotionVO::getCode) // Trích xuất trường "code"
			    .toArray(String[]::new));
		
		String urlGetByCode = baseUrl + EVOUCHER_PATH_GET_BY_CODE;
		log.info("evoucher get by codes url: " + urlGetByCode);
		
		
		HttpHeaders headers = genHeaders(params);
		
		log.info("evoucher get by codes request headers: " + headers.toString());
		log.info("evoucher get by codes request body: " + mapper.writeValueAsString(params));

		HttpEntity requestEntity = new HttpEntity(mapper.writeValueAsString(params), headers);
		
		ResponseWrapper responseGetByCodes = requestExtend(HttpMethod.POST, headers, String.class, requestEntity, EVoucherGetPromotionByCodeResponse.class, urlGetByCode, true);
		
		responseGetByCodes = setUpTestCase(responseGetByCodes);
		
		log.info("evoucher get by codes response headers: " + mapper.writeValueAsString(responseGetByCodes.getHeaders()));
		log.info("evoucher get by codes response body: " + mapper.writeValueAsString(responseGetByCodes.getBody()));

		HttpStatus status = responseGetByCodes.getStatus();
		if(status == null) {
			throw new RestException(CommonCode.NOT_FOUND, "Header response status code is not found: " + responseGetByCodes.getStatusCode());
		}
		if(status.is2xxSuccessful()) {
			EVoucherGetPromotionByCodeResponse promotionResponse = null;
			try {
				promotionResponse = (EVoucherGetPromotionByCodeResponse) responseGetByCodes.getBody();
			} catch (Exception e) {
				log.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Response from evoucher is not valid: " + responseGetByCodes.getBody().toString());
			}
			
			if(promotionResponse.getStatus() != 0) {
				handleErrorCode(promotionResponse.getStatus());
			} else {
				List<DataEVoucherGetPromotionByCode> listPromotion = promotionResponse.getData();
				
				// kiểm tra list voucher trả về từ evoucher có null không
				if(listPromotion == null) {
					throw new RestException(PromotionCode.DATA_NULL, "data response from evoucher null");
				}
				
				// kiểm tra list voucher trả về từ evoucher có rỗng không
				if(listPromotion.isEmpty()) {
					throw new RestException(PromotionCode.DATA_NULL, "data response from evoucher empty");
				}
				
//				if(listPromotion.size() == 1) {
//					if(listPromotion.get(0).getStatus().equals("not_exist"))
//					throw new RestException(CommonCode.NOT_FOUND, "Voucher is not exists");
//				}
				
				// kiểm tra list voucher response về từ evoucher có cùng size với list voucher request lên không
				if(bean.getPromotions().size() != listPromotion.size()) {
					throw new RestException(CommonCode.SYSTEM_ERROR, "voucher list response from evoucher is not same size with request");
				}
				
				// kiểm tra code request lên có tồn tại trong list voucher response về từ evoucher không
				for (PromotionVO promotionVO: bean.getPromotions()) {
					boolean codeExists = false;
					for (DataEVoucherGetPromotionByCode promotion: listPromotion) {
						if(promotionVO.getCode().equals(promotion.getCode())) {
							codeExists = true;
						}
					}
					if(!codeExists) {
						throw new RestException(CommonCode.SYSTEM_ERROR, "voucher list response from evoucher is not include " + promotionVO.getCode());
					}
	            }
				List<PromotionVO> promotionsTemp = new ArrayList<PromotionVO>();
				for(DataEVoucherGetPromotionByCode promotion: listPromotion) {
					PromotionVO promotionVO = new PromotionVO(promotion);
					promotionVO.setOrderId(bean.getOrder().getId());
					promotionVO.setCreatedAt(promotion.getCreatedAt());
					promotionVO.setUpdatedAt(promotion.getUpdatedAt());
					promotionVO.setStatus(promotion.getStatus());
					promotionVO.setSuccess(true);
					
					if(Utils.isNotEmpty(promotion.getCustomerId()) && !promotion.getCustomerId().equals(bean.getOrder().getPayerId())) {
						throw new RestException(PromotionCode.PAYER_ID_NOT_MATCH, "Người sử dụng không hợp lệ");
					}
					
					if(promotionVO.getStatus().equals(PromotionStatus.LOCKED.name())) {
						Map<String, Object> uuidParse = parseUuid(promotion.getLockUuid());
						String orderIdUUid = uuidParse.get("order_id").toString();
						String payerIdUuid = uuidParse.get("payer_id").toString();
						promotionVO.setSuccess(false);
						if(orderIdUUid.equals(bean.getOrder().getId()) && payerIdUuid.equals(bean.getOrder().getPayerId())) {
							promotionVO.setStatus(PromotionStatus.AUTHORIZED.name());
							promotionVO.setSuccess(true);
						}
					}
					
					promotionVO.setRawStatus(promotion.getRawStatus());
					promotionsTemp.add(promotionVO);
				}
				promotions = promotionsTemp;
			}
		} else {
			throw new RestException(CommonCode.SYSTEM_ERROR, "evoucher response error with header status = " + responseGetByCodes.getStatusCode());
		}
		
		// check tiếp với api check
		String urlCheck = baseUrl + EVOUCHER_PATH_CHECK;
		log.info("evoucher check url: " + urlCheck);
		
		Map<String, Object> paramsCheck = new HashMap<String, Object>();
		paramsCheck.put("codes", bean.getPromotions().stream()
			    .map(PromotionVO::getCode) // Trích xuất trường "code"
			    .toArray(String[]::new));
		
		Map<String,Object> info = new HashMap<String, Object>();
		info.put("payer_id", bean.getOrder().getPayerId());
		info.put("service_name", bean.getOrder().getPayerId());
		paramsCheck.put("info", info);
		HttpHeaders headersCheck = genHeaders(paramsCheck);
		
		log.info("evoucher check request headers: " + headersCheck.toString());
		log.info("evoucher check request body: " + mapper.writeValueAsString(paramsCheck));

		HttpEntity requestEntityCheck = new HttpEntity(mapper.writeValueAsString(paramsCheck), headersCheck);
		
		ResponseWrapper responseCheck = requestExtend(HttpMethod.POST, headersCheck, String.class, requestEntityCheck, EVoucherCheckPromotionResponse.class, urlCheck, true);
		
		log.info("evoucher check response headers: " + mapper.writeValueAsString(responseCheck.getHeaders()));
		log.info("evoucher check response body: " + mapper.writeValueAsString(responseCheck.getBody()));

		HttpStatus statusCheck = responseCheck.getStatus();
		if(statusCheck == null) {
			throw new RestException(CommonCode.NOT_FOUND, "Header response status code is not found: " + responseCheck.getStatusCode());
		}
		if(statusCheck.is2xxSuccessful()) {
			EVoucherCheckPromotionResponse checkPromotionResponse = null;
			try {
				checkPromotionResponse = (EVoucherCheckPromotionResponse) responseCheck.getBody();
			} catch (Exception e) {
				log.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Response from evoucher is not valid: " + responseCheck.getBody().toString());
			}
			
			if(checkPromotionResponse.getStatus() != 0) {
				handleErrorCode(checkPromotionResponse.getStatus());
			} else {
				DataEVoucherCheck dataCheck = checkPromotionResponse.getData();
				
				if(dataCheck == null) {
					throw new RestException(PromotionCode.DATA_NULL, "data response from evoucher null");
				}
				
				List<VoucherApplicable> vouchersApplicable = dataCheck.getVouchers();
				
				if(vouchersApplicable == null) {
					throw new RestException(PromotionCode.DATA_NULL, "List data.vouchers response from evoucher null");
				}
				
				if(vouchersApplicable.isEmpty()) {
					throw new RestException(PromotionCode.DATA_NULL, "List data.vouchers response from evoucher empty");
				}
				
				for(VoucherApplicable voucherApplicable: vouchersApplicable) {
					promotions = promotions.stream().filter(promotion -> promotion.getCode().equals(voucherApplicable.getCode())).map(promotion -> {
						if(!voucherApplicable.isApplicable()) {
							promotion.setStatus(PromotionStatus.NOT_APPLICABLE.name());
							log.info("Response from EVoucher, code: {} is not applicable", promotion.getCode());
						}
						
						promotion.setSuccess(voucherApplicable.isApplicable());
						promotion.setReason(voucherApplicable.getReason());
						return promotion;
					}).collect(Collectors.toList());
				}
			}
		}
	}
	
	private ResponseWrapper setUpTestCase(ResponseWrapper response) {
		switch (bean.getPromotions().get(0).getCode()) {
		case "00001":
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			response = new ResponseWrapper(headers, HttpStatus.GATEWAY_TIMEOUT, 403, null);
			return response;

		default:
			break;
		}
		return response;
	}
	
	private ResponseWrapper setUpTestCase1(ResponseWrapper response) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		EVoucherApproveResponse body = new EVoucherApproveResponse();
		DataEVoucherApprove data  = new DataEVoucherApprove();
		data.setUuid(bean.getOrder().getId() + "_" + bean.getOrder().getPayerId());
		String traceId = tracer.currentSpan().context().traceIdString();
		data.setRequestId(traceId);
		List<DataEVoucherGetPromotionByCode> vouchers = new ArrayList<>();
		for(PromotionVO promotionVO: bean.getPromotions()) {
			switch (promotionVO.getCode()) {
			case "TE4QGZS5DV":
			case "TECXTAJD4S":
			case "TE6J1Q5AY9":
			case "TEEFMOARVP":
			case "TE9PG2XDOA":
			case "TEXSMSBHV9":
			case "TE6717YZMT":
			case "TEJVF76C2G":
			case "TETHWOUHFK":
			case "TEU996T27R":
			case "TEONV5MOC1":
				
				DataEVoucherGetPromotionByCode item = new DataEVoucherGetPromotionByCode(promotionVO);
				item.setStatus("not_exist");
				vouchers.add(item);
				
				
				break;
				
			case "TEOOOKOKNX":
			case "TEP9KVFT9K":
			case "TEE6KGMEMG":
			case "TEVFD91O8E":
			case "TEQHX16NXU":
			case "TE5DCPO3HO":
			case "TEGC2QCJNY":
			case "TEA4JUVN3C":
			case "TES9269F66":
			case "TEG9T9579M":
			case "TEYJBFRA3Z":
			case "TEBUVRMWCA":
			case "TEKRDHFS6E":
			case "TEA1HCWKPV":
			case "TEC43B6VKC":
			case "TEN29958WW":
			case "TE6QJKAX3Q":
			case "TEYRCKX4BK":
			case "TEWUU657R9":
			case "TE17S49N4R":
			case "TEA7AMDQ9E":
			case "TEW4V8SBQN":
			case "TE8WR3ORSX":
			case "TEDQWJQK6R":
			case "TE1QUMU5KT":
			case "TEWO48CWHA":
			case "TEW6DRS8NS":
			case "TEH3528NR7":
			case "TETUUGJV82":
			case "TEE5JAXWUB":
			case "TEVEOMMDP3":
				body.setStatus(2015);
				body.setMessage("Test case mã lỗi 2015");
				return new ResponseWrapper(headers, HttpStatus.OK, 200, body);

			default:
//				item = new DataEVoucherGetPromotionByCode(promotionVO);
//				vouchers.add(item);
//				break;
				return null;
			}
		}
		data.setVouchers(vouchers);
		body.setData(data);
		
		response = new ResponseWrapper(headers, HttpStatus.OK, 200, body);
		
		return response;
	}

	@Override
	public void checkAndLock() throws IOException, GeneralSecurityException {
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("uuid", bean.getOrder().getId() + "_" + bean.getOrder().getPayerId());
		params.put("order_id", bean.getOrder().getId());
		params.put("payer_id", bean.getOrder().getPayerId());
		params.put("codes", bean.getPromotions().stream()
			    .map(PromotionVO::getCode) // Trích xuất trường "code"
			    .toArray(String[]::new));
		
		for(PromotionVO promotion: bean.getPromotions()) {
			switch (promotion.getCode()) {
			case "TEF2Y1PTJY":
			case "TEWZ3YWB5M":
			case "TENDOGFYS5":
				throw new RestException(CommonCode.SYSTEM_ERROR);

			default:
				break;
			}
		}
		
		
		String url = baseUrl + EVOUCHER_PATH_CHECK_AND_LOCK;
		log.info("evoucher check and lock url: " + url);
		
		HttpHeaders headers = genHeaders(params);
		
		log.info("evoucher check and lock request headers: " + headers.toString());
		log.info("evoucher check and lock request body: " + mapper.writeValueAsString(params));

		HttpEntity requestEntity = new HttpEntity(params, headers);
		
		ResponseWrapper response = requestExtend(HttpMethod.POST, headers, Map.class, requestEntity, EVoucherCheckAndLockResponse.class, url, true);
		
		log.info("evoucher check and lock response headers: " + mapper.writeValueAsString(response.getHeaders()));
		log.info("evoucher check and lock response body: " + mapper.writeValueAsString(response.getBody()));

		HttpStatus status = response.getStatus();
		if(status == null) {
			log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "Header response status code is not found: " + response.getStatusCode());
			throw new RestException(CommonCode.NOT_FOUND, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
		}
		if(status.is2xxSuccessful()) {
			EVoucherCheckAndLockResponse checkAndLockResponse = null;
			try {
				checkAndLockResponse = (EVoucherCheckAndLockResponse) response.getBody();
			} catch (Exception e) {
				log.error(e.getMessage(), e);
				log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "Response from evoucher is not valid: " + response.getBody().toString());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
			}
			
			if(checkAndLockResponse.getStatus() != 0) {
				handleErrorCode(checkAndLockResponse.getStatus());
			} else {
				List<DataEVoucherGetPromotionByCode> listPromotionResponseTotal = new ArrayList<DataEVoucherGetPromotionByCode>();
				DataEVoucherCheckAndLock dataCheckAndLock = checkAndLockResponse.getData();
				
				if(dataCheckAndLock == null) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "data response from evoucher null");
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				
				DataEVoucherCheckAndLock.Success successDataCheckAndLock = dataCheckAndLock.getSuccess();
				DataEVoucherCheckAndLock.Failed failedDataCheckAndLock = dataCheckAndLock.getFailed();
				
				if(successDataCheckAndLock == null) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "data.success response from evoucher null");
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				if(successDataCheckAndLock.getData() == null) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "data.success.data response from evoucher null");
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				if(failedDataCheckAndLock == null) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "data.failed response from evoucher null");
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				if(failedDataCheckAndLock.getData() == null) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "data.failed.data response from evoucher null");
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				if(successDataCheckAndLock.getCount() + failedDataCheckAndLock.getCount() != promotions.size()) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "sum success.count and failed.count from evoucher response is not equals with request promotions size");
					throw new RestException(CommonCode.CONFLICT, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				if(successDataCheckAndLock.getData().size() + failedDataCheckAndLock.getData().size() != promotions.size()) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "sum success.data.size() and failed.data.size() from evoucher response is not equals with request promotions size");
					throw new RestException(CommonCode.CONFLICT, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				List<DataEVoucherGetPromotionByCode> successPromotions = successDataCheckAndLock.getData();
				List<DataEVoucherGetPromotionByCode> failedPromotions = failedDataCheckAndLock.getData();
				listPromotionResponseTotal.addAll(successPromotions);
				listPromotionResponseTotal.addAll(failedPromotions);
				
				List<PromotionVO> listPromotionTemp = new ArrayList<PromotionVO>();
				
				// kiểm tra tồn tại voucher hay không
				for(PromotionVO promotionVO: promotions) {
					boolean codeExists = false;
					for(DataEVoucherGetPromotionByCode promotionResponseTemp: listPromotionResponseTotal) {
						if(promotionResponseTemp.getCode().equals(promotionVO.getCode())) {
							codeExists = true;
						}
					}
					if(!codeExists) {
						log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "voucher list response from evoucher is not include " + promotionVO.getCode());
						throw new RestException(CommonCode.SYSTEM_ERROR, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
					}
				}
				
				// kiểm tra danh sách thành công -> log sự thay đổi và set sự thay đổi giá trị
				for(PromotionVO promotionVO: promotions) {
					for(DataEVoucherGetPromotionByCode promotionSuccessResponseTemp: successPromotions) {
						if(promotionSuccessResponseTemp.getCode().equals(promotionVO.getCode())) {
							if(!promotionSuccessResponseTemp.getDiscountAmount().equals(promotionVO.getAmount())) {
								log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "voucher " + promotionVO.getCode() + " response from evoucher has change amount -> wrong!");
								throw new RestException(CommonCode.CONFLICT, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getName()) && !promotionVO.getName().equals(promotionSuccessResponseTemp.getName())) {
								log.info("voucher {} has name change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getName()), String.valueOf(promotionSuccessResponseTemp.getName()));
								promotionVO.setName(promotionSuccessResponseTemp.getName());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getDescribe()) && !promotionVO.getDescribe().equals(promotionSuccessResponseTemp.getDescribe())) {
								log.info("voucher {} has describe change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getDescribe()), String.valueOf(promotionSuccessResponseTemp.getDescribe()));
								promotionVO.setDescribe(promotionSuccessResponseTemp.getDescribe());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getStatus()) && !promotionVO.getStatus().equals(promotionSuccessResponseTemp.getStatus())) {
								log.info("voucher {} has status change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getStatus()), String.valueOf(promotionSuccessResponseTemp.getStatus()));
								promotionVO.setStatus(promotionSuccessResponseTemp.getStatus());
								promotionVO.setRawStatus(promotionSuccessResponseTemp.getRawStatus());
								
//								if(!String.valueOf(promotionVO.getStatus()).equals(PromotionStatus.LOCKED.name()) && promotionSuccessResponseTemp.getStatus().equals(PromotionStatus.LOCKED.name()) && dataCheckAndLock.getUuid().equals(bean.getOrder().getId())) {
//									promotionVO.setStatus(PromotionStatus.RELOCKED_OK.name());
//								}
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getCreatedBy()) && !promotionVO.getCreatedBy().equals(promotionSuccessResponseTemp.getCreatedBy())) {
								log.info("voucher {} has created_by change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getCreatedBy()), String.valueOf(promotionSuccessResponseTemp.getCreatedBy()));
								promotionVO.setCreatedBy(promotionSuccessResponseTemp.getCreatedBy());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getCreatedFor()) && !promotionVO.getCreatedFor().equals(promotionSuccessResponseTemp.getCreatedFor())) {
								log.info("voucher {} has created_for change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getCreatedFor()), String.valueOf(promotionSuccessResponseTemp.getCreatedFor()));
								promotionVO.setCreatedFor(promotionSuccessResponseTemp.getCreatedFor());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getEndDate()) && (Utils.isEmpty(promotionVO.getEndDate()) || !promotionVO.getEndDate().equals(promotionSuccessResponseTemp.getEndDate()))) {
								log.info("voucher {} has end_date change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getEndDate()), String.valueOf(promotionSuccessResponseTemp.getEndDate()));
								promotionVO.setEndDate(promotionSuccessResponseTemp.getEndDate());
							}
							promotionVO.setSuccess(true);
							listPromotionTemp.add(promotionVO);
						}
					}
				}
				
				// kiểm tra danh sách thất bại -> set lại status và reason
				for(PromotionVO promotionVO: promotions) {
					for(DataEVoucherGetPromotionByCode promotionFailedResponseTemp: failedPromotions) {
						if(promotionFailedResponseTemp.getCode().equals(promotionVO.getCode())) {
							if(Utils.isNotEmpty(promotionFailedResponseTemp.getStatus()) && !promotionVO.getStatus().equals(promotionFailedResponseTemp.getStatus())) {
								log.info("voucher {} has status change from {} to {}", String.valueOf(promotionVO.getStatus()), String.valueOf(promotionFailedResponseTemp.getStatus()));
								promotionVO.setRawStatus(promotionFailedResponseTemp.getRawStatus());
								promotionVO.setStatus(promotionFailedResponseTemp.getStatus() + "_BEFORE");
							}
							log.info("voucher {} has reason change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getReason()), String.valueOf(promotionFailedResponseTemp.getReason()));
							promotionVO.setReason(promotionFailedResponseTemp.getReason());
							
							promotionVO.setSuccess(false);
							listPromotionTemp.add(promotionVO);
						}
					}
				}
				
				// cân nhắc xem có cần sắp xếp lại cho đúng thứ tự không?
				
				promotions = listPromotionTemp;
			}
		} else {
			log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "evoucher response error with header status = " + response.getStatusCode());
			throw new RestException(CommonCode.SYSTEM_ERROR, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
		}
	}

	@Override
	public void lock() {
		String traceId = tracer.currentSpan().context().traceIdString();
	}

	@Override
	public void approve() throws IOException, GeneralSecurityException {
		String traceId = tracer.currentSpan().context().traceIdString();
		switch (bean.getPromotions().get(0).getCode()) {
		case "TEPKFXX14E":
		case "TEJ4KGQFAH": 
		case "TE1K6XZH2G":
		case "TE4R4NHQTC":
		case "TE2E1D4J1M":
			
		case "TEUC4T2GH7":
			throw new RestException(CommonCode.SYSTEM_ERROR);
		case "TEK9WSCHWU":
		case "TEWUCPPU6H":
		case "TE8EONS2V2":
		case "TESMONX4NH":
		case "TEM23B1J8G":
		case "TE3TWVK4AT":
		case "TE7FQ9PBM4":
		case "TECXTAJD4S":
		case "TE6J1Q5AY9":
		case "TEEFMOARVP":
		case "TE9PG2XDOA":
		case "TEXSMSBHV9":
		case "TE6717YZMT":
		case "TEJVF76C2G":
		case "TEVFD91O8E":
		case "TEU996T27R":
		case "TEONV5MOC1":
		case "TEP9KVFT9K":
		case "TE5DCPO3HO":
		case "TEGC2QCJNY":
		case "TEA4JUVN3C":
		case "TES9269F66":
		case "TEG9T9579M":
		case "TEYJBFRA3Z":
		case "TEBUVRMWCA":
		case "TEQHX16NXU":
		case "TEA1HCWKPV":
		case "TETHWOUHFK":
		case "TEKRDHFS6E":
		case "TEE6KGMEMG":
		case "TEC43B6VKC":
		case "TEN29958WW":
		case "TE6QJKAX3Q":
		case "TEYRCKX4BK":
		case "TEW6DRS8NS":
		case "TEE5JAXWUB":
		case "TEH3528NR7":
		case "TETUUGJV82":
		case "TEVEOMMDP3":
		case "TEEYS23BTA":
		case "TE11H1J2VO":
		case "TE7N62TSJM":
		case "TENGEHM1ZM":
		case "TEM17CSOOR":
		case "TEJ2BJK7ZZ":
		case "TEBU92GHT6":
		case "TEHNXWKCQG":
		case "TE8NEANW7Y":
		case "TEPM7WKTRM":
		case "TEMPSPQFZS":
		case "TE3GUKM596":
		case "TETCHWRQBQ":
		case "TEJ23A1MZK":
		case "TE5EX1PH4Y":
		case "TEQHG6QMVT":
		case "TEWUU657R9":
		case "TE17S49N4R":
		case "TEA7AMDQ9E":
		case "TEW4V8SBQN":
		case "TEDQWJQK6R":
		case "TE8WR3ORSX":
		case "TEWO48CWHA":
		case "TE1QUMU5KT":
			
			if(!repay)
				throw new RestException(CommonCode.SYSTEM_ERROR);

		default:
			break;
		}
		
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("uuid", bean.getOrder().getId() + "_" + bean.getOrder().getPayerId());
		
		String url = baseUrl + EVOUCHER_PATH_APPROVE;
		log.info("evoucher approve url: " + url);
		
		HttpHeaders headers = genHeaders(params);
		
		log.info("evoucher approve request headers: " + headers.toString());
		log.info("evoucher approve request body: " + mapper.writeValueAsString(params));

		HttpEntity requestEntity = new HttpEntity(mapper.writeValueAsString(params), headers);
		
		ResponseWrapper response = null;
		if(Utils.isNotProduct(env)) {
			response = setUpTestCase1(response);
			if(response == null) {
				response = requestExtend(HttpMethod.POST, headers, Map.class, requestEntity, EVoucherApproveResponse.class, url, true);
			}
		} else { 
			response = requestExtend(HttpMethod.POST, headers, Map.class, requestEntity, EVoucherApproveResponse.class, url, true);
		}
		
		log.info("evoucher approve response headers: " + mapper.writeValueAsString(response.getHeaders()));
		log.info("evoucher approve response body: " + mapper.writeValueAsString(response.getBody()));

		HttpStatus status = response.getStatus();
		if(status == null) {
			log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "Header response status code is not found: " + response.getStatusCode());
			throw new RestException(CommonCode.NOT_FOUND, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
		}
		if(status.is2xxSuccessful()) {
			EVoucherApproveResponse approveResponse = null;
			try {
				approveResponse = (EVoucherApproveResponse) response.getBody();
			} catch (Exception e) {
				log.error(e.getMessage(), e);
				log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "Response from evoucher is not valid: " + response.getBody().toString());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
			}
			
			if(approveResponse.getStatus() != 0) {
				handleErrorCode(approveResponse.getStatus());
			} else {
				List<PromotionVO> listPromotionTemp = new ArrayList<PromotionVO>();
				DataEVoucherApprove dataApprove = approveResponse.getData();
				
				if(dataApprove == null) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: data response from evoucher null", bean.getOrder().getId());
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				
				if(Utils.isEmpty(dataApprove.getRequestId()) || !dataApprove.getRequestId().equals(traceId)) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: data.request_id not match or data.request_id response from evoucher null", bean.getOrder().getId());
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				
				List<DataEVoucherGetPromotionByCode> vouchers = dataApprove.getVouchers();
				if(vouchers.isEmpty()) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: data.vouchers response from evoucher is empty", bean.getOrder().getId());
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				
				if(bean.getPromotions().size() != vouchers.size()) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: voucher list response from evoucher is not same size with request", bean.getOrder().getId());
					throw new RestException(CommonCode.SYSTEM_ERROR, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				
				// kiểm tra tồn tại voucher hay không
				for(PromotionVO promotionVO: promotions) {
					boolean codeExists = false;
					for(DataEVoucherGetPromotionByCode promotionResponseTemp: vouchers) {
						if(promotionResponseTemp.getCode().equals(promotionVO.getCode())) {
							codeExists = true;
						}
					}
					if(!codeExists) {
						log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: voucher list response from evoucher is not include {}", bean.getOrder().getId(), promotionVO.getCode());
						throw new RestException(CommonCode.SYSTEM_ERROR, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
					}
				}
				
				for(DataEVoucherGetPromotionByCode promotionSuccessResponseTemp: vouchers) {
					if(!promotionSuccessResponseTemp.getRawStatus().equals("consumed")) {
						log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "voucher " + promotionSuccessResponseTemp.getCode() + " response from evoucher has status is not consumed -> wrong!");
						throw new RestException(CommonCode.CONFLICT, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
					}
				}
				
				for(PromotionVO promotionVO: promotions) {
					for(DataEVoucherGetPromotionByCode promotionSuccessResponseTemp: vouchers) {
						if(promotionSuccessResponseTemp.getCode().equals(promotionVO.getCode())) {
							if(!promotionSuccessResponseTemp.getDiscountAmount().equals(promotionVO.getAmount())) {
								log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "voucher " + promotionVO.getCode() + " response from evoucher has change amount -> wrong!");
								throw new RestException(CommonCode.CONFLICT, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getName()) && !promotionVO.getName().equals(promotionSuccessResponseTemp.getName())) {
								log.info("voucher {} has name change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getName()), String.valueOf(promotionSuccessResponseTemp.getName()));
								promotionVO.setName(promotionSuccessResponseTemp.getName());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getDescribe()) && !promotionVO.getDescribe().equals(promotionSuccessResponseTemp.getDescribe())) {
								log.info("voucher {} has describe change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getDescribe()), String.valueOf(promotionSuccessResponseTemp.getDescribe()));
								promotionVO.setDescribe(promotionSuccessResponseTemp.getDescribe());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getRawStatus()) && !promotionVO.getRawStatus().equals(promotionSuccessResponseTemp.getRawStatus())) {
								log.info("voucher {} has status change from {}({}) to {}({})", promotionVO.getCode(), String.valueOf(promotionVO.getStatus()), String.valueOf(promotionVO.getRawStatus()), String.valueOf(promotionSuccessResponseTemp.getStatus()), String.valueOf(promotionSuccessResponseTemp.getRawStatus()));
								promotionVO.setRawStatus(promotionSuccessResponseTemp.getRawStatus());
								promotionVO.setStatus(promotionSuccessResponseTemp.getStatus());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getCreatedBy()) && !promotionVO.getCreatedBy().equals(promotionSuccessResponseTemp.getCreatedBy())) {
								log.info("voucher {} has created_by change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getCreatedBy()), String.valueOf(promotionSuccessResponseTemp.getCreatedBy()));
								promotionVO.setCreatedBy(promotionSuccessResponseTemp.getCreatedBy());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getCreatedFor()) && !promotionVO.getCreatedFor().equals(promotionSuccessResponseTemp.getCreatedFor())) {
								log.info("voucher {} has created_for change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getCreatedFor()), String.valueOf(promotionSuccessResponseTemp.getCreatedFor()));
								promotionVO.setCreatedFor(promotionSuccessResponseTemp.getCreatedFor());
							}
							listPromotionTemp.add(promotionVO);
						}
					}
				}
				
				// cân nhắc xem có cần sắp xếp lại cho đúng thứ tự không?
				
				promotions = listPromotionTemp;
			}
		} else {
			throw new RestException(CommonCode.SYSTEM_ERROR, "evoucher response error with header status = " + response.getStatusCode());
		}
		
	}
	
	private Map<String, Object> parseUuid(String uuid) {
		String[] uuidArr = uuid.split("_");
		String orderId = uuidArr[0];
		String payerId = uuidArr[1];
		
		Map<String, Object> data = new HashMap();
		data.put("order_id", orderId);
		data.put("payer_id", payerId);
		
		return data;
	}

	@Override
	public void unlock() throws JsonProcessingException, IOException, GeneralSecurityException {
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("uuid", bean.getOrder().getId() + "_" + bean.getOrder().getPayerId());
		params.put("codes", bean.getPromotions().stream()
			    .map(PromotionVO::getCode) // Trích xuất trường "code"
			    .toArray(String[]::new));
		
		for(PromotionVO promotion: bean.getPromotions()) {
			switch (promotion.getCode()) {
			case "TEJE6QK8AD":
			case "TEDFY1RPQF":
			case "TEVM2D886K":
			case "TE33Z2K3XT":
			case "TEKFOSUOUQ":
			case "TEG5PYGJS8":
			case "TETHWOUHFK":
			case "TE28UYKSAA":
			case "TE5XARM3VY":
				if(retryUnlockNum > 1) {
					break;
				}
				throw new RestException(CommonCode.SYSTEM_ERROR);
			case "TEWO48CWHA":
			case "TE69ZO3DHG":
			case "TESQ456QBW":
			case "TE5Y942Q5H":
				throw new RestException(CommonCode.SYSTEM_ERROR);
			default:
				break;
			}
		}
		
		String url = baseUrl + EVOUCHER_PATH_UNLOCK;
		log.info("evoucher unlock url: " + url);
		
		HttpHeaders headers = genHeaders(params);
		
		log.info("evoucher unlock request headers: " + headers.toString());
		log.info("evoucher unlock request body: " + mapper.writeValueAsString(params));

		HttpEntity requestEntity = new HttpEntity(mapper.writeValueAsString(params), headers);
		
		ResponseWrapper response = requestExtend(HttpMethod.POST, headers, String.class, requestEntity, EVoucherUnlockResponse.class, url, true);
		
		response = setUpTestCase(response);
		
		log.info("evoucher unlock response headers: " + mapper.writeValueAsString(response.getHeaders()));
		log.info("evoucher unlock response body: " + mapper.writeValueAsString(response.getBody()));

		HttpStatus status = response.getStatus();
		if(status == null) {
			throw new RestException(CommonCode.NOT_FOUND, "Header response status code is not found: " + response.getStatusCode());
		}
		if(status.is2xxSuccessful()) {
			EVoucherUnlockResponse unlockResponse = null;
			try {
				unlockResponse = (EVoucherUnlockResponse) response.getBody();
			} catch (Exception e) {
				log.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Response from evoucher is not valid: " + response.getBody().toString());
			}
			
			if(unlockResponse.getStatus() != 0) {
				handleErrorCode(unlockResponse.getStatus());
			} else {
				List<DataEVoucherGetPromotionByCode> listPromotionResponseTotal = new ArrayList<DataEVoucherGetPromotionByCode>();
				DataEVoucherCheckAndLock dataUnlock = unlockResponse.getData();
				
				if(dataUnlock == null) {
					throw new RestException(PromotionCode.DATA_NULL, "data response from evoucher null");
				}
				Map<String, Object> uuidParse = parseUuid(dataUnlock.getUuid());
				String orderIdUUid = uuidParse.get("order_id").toString();
				String payerIdUuid = uuidParse.get("payer_id").toString();
				// kiểm tra uuid có khớp với đơn hàng không
				if(!orderIdUUid.equals(bean.getOrder().getId()) && payerIdUuid.equals(bean.getOrder().getPayerId())) {
					throw new RestException(CommonCode.CONFLICT, "uuid response from voucher not match with order wallet");
				}
				
				// danh sách thành công, thất bại
				DataEVoucherCheckAndLock.Success successDataUnlock = dataUnlock.getSuccess();
				DataEVoucherCheckAndLock.Failed failedDataUnlock = dataUnlock.getFailed();
				
				if(successDataUnlock == null) {
					throw new RestException(PromotionCode.DATA_NULL, "data.success response from evoucher null");
				}
				if(successDataUnlock.getData() == null) {
					throw new RestException(PromotionCode.DATA_NULL, "data.success.data response from evoucher null");
				}
				if(failedDataUnlock == null) {
					throw new RestException(PromotionCode.DATA_NULL, "data.failed response from evoucher null");
				}
				if(failedDataUnlock.getData() == null) {
					throw new RestException(PromotionCode.DATA_NULL, "data.failed.data response from evoucher null");
				}
				if(successDataUnlock.getCount() + failedDataUnlock.getCount() != promotions.size()) {
					throw new RestException(CommonCode.CONFLICT, "sum success.count and failed.count from evoucher response is not equals with request promotions size");
				}
				if(successDataUnlock.getData().size() + failedDataUnlock.getData().size() != promotions.size()) {
					throw new RestException(CommonCode.CONFLICT, "sum success.data.size() and failed.data.size() from evoucher response is not equals with request promotions size");
				}
				List<DataEVoucherGetPromotionByCode> successPromotions = successDataUnlock.getData();
				List<DataEVoucherGetPromotionByCode> failedPromotions = failedDataUnlock.getData();
				listPromotionResponseTotal.addAll(successPromotions);
				listPromotionResponseTotal.addAll(failedPromotions);
				
				List<PromotionVO> listPromotionTemp = new ArrayList<PromotionVO>();
				
				// kiểm tra tồn tại voucher hay không
				for(PromotionVO promotionVO: promotions) {
					boolean codeExists = false;
					for(DataEVoucherGetPromotionByCode promotionResponseTemp: listPromotionResponseTotal) {
						if(promotionResponseTemp.getCode().equals(promotionVO.getCode())) {
							codeExists = true;
						}
					}
					if(!codeExists) {
						throw new RestException(CommonCode.SYSTEM_ERROR, "voucher list response from evoucher is not include " + promotionVO.getCode());
					}
				}
				
				// kiểm tra danh sách thành công -> log sự thay đổi và set sự thay đổi giá trị
				for(PromotionVO promotionVO: promotions) {
					for(DataEVoucherGetPromotionByCode promotionSuccessResponseTemp: successPromotions) {
						if(promotionSuccessResponseTemp.getCode().equals(promotionVO.getCode())) {
							if(!promotionSuccessResponseTemp.getDiscountAmount().equals(promotionVO.getAmount())) {
								throw new RestException(CommonCode.CONFLICT, "voucher " + promotionVO.getCode() + " response from evoucher has change amount -> wrong!");
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getName()) && !promotionVO.getName().equals(promotionSuccessResponseTemp.getName())) {
								log.info("voucher {} has name change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getName()), String.valueOf(promotionSuccessResponseTemp.getName()));
								promotionVO.setName(promotionSuccessResponseTemp.getName());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getDescribe()) && !promotionVO.getDescribe().equals(promotionSuccessResponseTemp.getDescribe())) {
								log.info("voucher {} has describe change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getDescribe()), String.valueOf(promotionSuccessResponseTemp.getDescribe()));
								promotionVO.setDescribe(promotionSuccessResponseTemp.getDescribe());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getStatus()) && !promotionVO.getStatus().equals(promotionSuccessResponseTemp.getStatus())) {
								log.info("voucher {} has status change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getStatus()), String.valueOf(promotionSuccessResponseTemp.getStatus()));
								// promotionVO.setStatus(promotionSuccessResponseTemp.getStatus());
								promotionVO.setStatus(PromotionStatus.UNLOCKED.name());
								promotionVO.setRawStatus(promotionSuccessResponseTemp.getRawStatus());
							}
							log.info("promotionSuccessResponseTemp: " + mapper.writeValueAsString(promotionSuccessResponseTemp));
							log.info("promotionVO: " + mapper.writeValueAsString(promotionVO));
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getCreatedBy()) && (Utils.isEmpty(promotionVO.getCreatedBy()) || !promotionVO.getCreatedBy().equals(promotionSuccessResponseTemp.getCreatedBy()))) {
								log.info("voucher {} has created_by change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getCreatedBy()), String.valueOf(promotionSuccessResponseTemp.getCreatedBy()));
								promotionVO.setCreatedBy(promotionSuccessResponseTemp.getCreatedBy());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getCreatedFor()) && (Utils.isEmpty(promotionVO.getCreatedFor()) || !promotionVO.getCreatedFor().equals(promotionSuccessResponseTemp.getCreatedFor()))) {
								log.info("voucher {} has created_for change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getCreatedFor()), String.valueOf(promotionSuccessResponseTemp.getCreatedFor()));
								promotionVO.setCreatedFor(promotionSuccessResponseTemp.getCreatedFor());
							}
							listPromotionTemp.add(promotionVO);
						}
					}
				}
				
				// kiểm tra danh sách thất bại -> set lại status và reason
				for(PromotionVO promotionVO: promotions) {
					for(DataEVoucherGetPromotionByCode promotionFailedResponseTemp: failedPromotions) {
						if(promotionFailedResponseTemp.getCode().equals(promotionVO.getCode())) {
//							if(Utils.isNotEmpty(promotionFailedResponseTemp.getStatus()) && !promotionVO.getStatus().equals(promotionFailedResponseTemp.getStatus())) {
								log.info("voucher {} has raw status change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getRawStatus()), String.valueOf(promotionFailedResponseTemp.getRawStatus()));
								promotionVO.setRawStatus(promotionFailedResponseTemp.getRawStatus());
//								promotionVO.setStatus(promotionFailedResponseTemp.getStatus());
//							}
							log.info("voucher {} has reason change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getReason()), String.valueOf(promotionFailedResponseTemp.getReason()));
							promotionVO.setReason(promotionFailedResponseTemp.getReason());
							listPromotionTemp.add(promotionVO);
						}
					}
				}
				
				// cân nhắc xem có cần sắp xếp lại cho đúng thứ tự không?
				
				promotions = listPromotionTemp;
			}
		} else {
			throw new RestException(CommonCode.SYSTEM_ERROR, "evoucher response error with header status = " + response.getStatusCode());
		}
	}
	
	@Override
	protected void revert() throws JsonProcessingException, IOException, GeneralSecurityException {
		String traceId = tracer.currentSpan().context().traceIdString();
		
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("uuid", bean.getOrder().getId() + "_" + bean.getOrder().getPayerId());
		params.put("codes", bean.getPromotions().stream()
			    .map(PromotionVO::getCode) // Trích xuất trường "code"
			    .toArray(String[]::new));
		
		
		String url = baseUrl + EVOUCHER_PATH_REVERT;
		log.info("evoucher revert url: " + url);
		
		HttpHeaders headers = genHeaders(params);
		
		log.info("evoucher revert request headers: " + headers.toString());
		log.info("evoucher revert request body: " + mapper.writeValueAsString(params));

		HttpEntity requestEntity = new HttpEntity(mapper.writeValueAsString(params), headers);
		
		ResponseWrapper response = requestExtend(HttpMethod.POST, headers, String.class, requestEntity, EVoucherRevertResponse.class, url, true);
		
		response = setUpTestCase(response);
		
		log.info("evoucher revert response headers: " + mapper.writeValueAsString(response.getHeaders()));
		log.info("evoucher revert response body: " + mapper.writeValueAsString(response.getBody()));

		HttpStatus status = response.getStatus();
		if(status == null) {
			log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "Header response status code is not found: " + response.getStatusCode());
			throw new RestException(CommonCode.NOT_FOUND, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
		}
		if(status.is2xxSuccessful()) {
			EVoucherRevertResponse revertResponse = null;
			try {
				revertResponse = (EVoucherRevertResponse) response.getBody();
			} catch (Exception e) {
				log.error(e.getMessage(), e);
				log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "Response from evoucher is not valid: " + response.getBody().toString());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
			}
			
			if(revertResponse.getStatus() != 0) {
				handleErrorCode(revertResponse.getStatus());
			} else {
				List<PromotionVO> listPromotionTemp = new ArrayList<PromotionVO>();
				DataEVoucherRevert dataRevert = revertResponse.getData();
				
				if(dataRevert == null) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: data response from evoucher null", bean.getOrder().getId());
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				
//				if(Utils.isEmpty(dataRevert.getRequestId()) || !dataRevert.getRequestId().equals(traceId)) {
//					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: data.request_id not match or data.request_id response from evoucher null", bean.getOrder().getId());
//					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
//				}
				
				List<DataEVoucherGetPromotionByCode> vouchers = dataRevert.getVouchers();
				if(vouchers.isEmpty()) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: data.vouchers response from evoucher is empty", bean.getOrder().getId());
					throw new RestException(PromotionCode.DATA_NULL, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				
				if(bean.getPromotions().size() != vouchers.size()) {
					log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: voucher list response from evoucher is not same size with request", bean.getOrder().getId());
					throw new RestException(CommonCode.SYSTEM_ERROR, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
				}
				
				// kiểm tra tồn tại voucher hay không
				for(PromotionVO promotionVO: promotions) {
					boolean codeExists = false;
					for(DataEVoucherGetPromotionByCode promotionResponseTemp: vouchers) {
						if(promotionResponseTemp.getCode().equals(promotionVO.getCode())) {
							codeExists = true;
						}
					}
					if(!codeExists) {
						log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: voucher list response from evoucher is not include {}", bean.getOrder().getId(), promotionVO.getCode());
						throw new RestException(CommonCode.SYSTEM_ERROR, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
					}
				}
				
				for(DataEVoucherGetPromotionByCode promotionSuccessResponseTemp: vouchers) {
					if(!promotionSuccessResponseTemp.getRawStatus().equals("issued")) {
						log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "voucher " + promotionSuccessResponseTemp.getCode() + " response from evoucher has status is not issued after revert -> wrong!");
						throw new RestException(CommonCode.CONFLICT, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
					}
				}
				
				for(PromotionVO promotionVO: promotions) {
					for(DataEVoucherGetPromotionByCode promotionSuccessResponseTemp: vouchers) {
						if(promotionSuccessResponseTemp.getCode().equals(promotionVO.getCode())) {
							if(!promotionSuccessResponseTemp.getDiscountAmount().equals(promotionVO.getAmount())) {
								log.error("Message: Giao dịch đang chờ xử lý, vui lòng thử lại sau! - OrderID: {} - Reason: {}", bean.getOrder().getId(), "voucher " + promotionVO.getCode() + " response from evoucher has change amount -> wrong!");
								throw new RestException(CommonCode.CONFLICT, "Giao dịch đang chờ xử lý, vui lòng thử lại sau!");
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getName()) && !promotionVO.getName().equals(promotionSuccessResponseTemp.getName())) {
								log.info("voucher {} has name change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getName()), String.valueOf(promotionSuccessResponseTemp.getName()));
								promotionVO.setName(promotionSuccessResponseTemp.getName());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getDescribe()) && !promotionVO.getDescribe().equals(promotionSuccessResponseTemp.getDescribe())) {
								log.info("voucher {} has describe change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getDescribe()), String.valueOf(promotionSuccessResponseTemp.getDescribe()));
								promotionVO.setDescribe(promotionSuccessResponseTemp.getDescribe());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getRawStatus()) && (Utils.isEmpty(promotionVO.getRawStatus()) || !promotionVO.getRawStatus().equals(promotionSuccessResponseTemp.getRawStatus()))) {
								log.info("voucher {} has status change from {}({}) to {}({})", promotionVO.getCode(), String.valueOf(promotionVO.getStatus()), String.valueOf(promotionVO.getRawStatus()), String.valueOf(PromotionStatus.REVERTED.name()), String.valueOf(promotionSuccessResponseTemp.getRawStatus()));
								promotionVO.setRawStatus(promotionSuccessResponseTemp.getRawStatus());
//								promotionVO.setStatus(promotionSuccessResponseTemp.getStatus());
								promotionVO.setStatus(PromotionStatus.REVERTED.name());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getCreatedBy()) && (Utils.isEmpty(promotionVO.getCreatedBy()) || !promotionVO.getCreatedBy().equals(promotionSuccessResponseTemp.getCreatedBy()))) {
								log.info("voucher {} has created_by change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getCreatedBy()), String.valueOf(promotionSuccessResponseTemp.getCreatedBy()));
								promotionVO.setCreatedBy(promotionSuccessResponseTemp.getCreatedBy());
							}
							if(Utils.isNotEmpty(promotionSuccessResponseTemp.getCreatedFor()) && (Utils.isEmpty(promotionVO.getCreatedFor()) || !promotionVO.getCreatedFor().equals(promotionSuccessResponseTemp.getCreatedFor()))) {
								log.info("voucher {} has created_for change from {} to {}", promotionVO.getCode(), String.valueOf(promotionVO.getCreatedFor()), String.valueOf(promotionSuccessResponseTemp.getCreatedFor()));
								promotionVO.setCreatedFor(promotionSuccessResponseTemp.getCreatedFor());
							}
							listPromotionTemp.add(promotionVO);
						}
					}
				}
				
				// cân nhắc xem có cần sắp xếp lại cho đúng thứ tự không?
				
				promotions = listPromotionTemp;
			}
		}
	}

	
	private String genSignature(String body) throws IOException, GeneralSecurityException {
		PrivateKey privateKey = SecurityUtils.getPrivateKey(privKey);

		String signature = SecurityUtils.sign(body, privateKey, Algorithm.SHA1withRSA.name());

		PublicKey publicKey = SecurityUtils.getPublicKey(pubKey);
		boolean verifySign = SecurityUtils.verifySign(body, signature, publicKey, Algorithm.SHA1withRSA.name());
		log.info("verifySign: "+ verifySign);

		return signature;
	}
	
	private void handleErrorCode(int status) {
		switch (status) {
		case 2000:
			throw new RestException(PromotionCode.CANNOT_LOCK_VOUCHER, "evoucher response " + status);
		case 2001:
			throw new RestException(PromotionCode.VOUCHER_NOT_LOCKED, "evoucher response " + status);
		case 2002:
			throw new RestException(PromotionCode.VOUCHER_ALREADY_CONSUMED, "evoucher response " + status);
		case 2003:
			throw new RestException(PromotionCode.TRANS_ID_NOT_CORRECT, "evoucher response " + status);
		case 2004:
			throw new RestException(PromotionCode.TRANS_IS_PROCESSING, "evoucher response " + status);
		case 2005:
			throw new RestException(PromotionCode.VOUCHER_NOT_ISSUED, "evoucher response " + status);
		case 2006:
			throw new RestException(PromotionCode.VOUCHER_IS_EVICTED, "evoucher response " + status);
		case 2007:
			throw new RestException(PromotionCode.UUID_EXISTS, "evoucher response " + status);
		case 2008:
			throw new RestException(PromotionCode.UUID_NOT_FOUND, "evoucher response " + status);
		case 2009:
			throw new RestException(PromotionCode.VOUCHER_IN_USED, "evoucher response " + status);
		case 2010:
			throw new RestException(PromotionCode.TRANSACTION_HAS_NO_VOUCHER, "evoucher response " + status);
		case 2011:
			throw new RestException(PromotionCode.VOUCHER_IS_NOT_GENERATED, "evoucher response " + status);
		case 2012:
			throw new RestException(PromotionCode.PARTNER_IS_NOT_CORRECT, "evoucher response " + status);
		case 2013:
			throw new RestException(PromotionCode.VOUCHER_EXPIRED, "evoucher response " + status);
		case 2014:
			throw new RestException(PromotionCode.EXPIRED_TIME_NOT_VALID, "evoucher response " + status);
		case 2015:
			throw new RestException(PromotionCode.UUID_ALREADY_DONE, "evoucher response " + status);
		case 2016:
			throw new RestException(PromotionCode.PAYER_ID_NOT_MATCH, "evoucher response " + status);
		default:
			throw new RestException(PromotionCode.STATUS_UNKNOWN, "Trạng thái không xác định: " + status);
		}
	}

	@Override
	public ClientHttpRequestFactory clientHttpRequestFactory() {
		int timeout = 60000;
        HttpComponentsClientHttpRequestFactory clientHttpRequestFactory = new HttpComponentsClientHttpRequestFactory();
        clientHttpRequestFactory.setConnectionRequestTimeout(timeout);
        clientHttpRequestFactory.setReadTimeout(timeout);
        clientHttpRequestFactory.setConnectTimeout(timeout);
        return clientHttpRequestFactory;
    }
	
	private HttpHeaders genHeaders(Map<String, Object> params) throws JsonProcessingException, IOException, GeneralSecurityException {
		String traceId = tracer.currentSpan().context().traceIdString();
		
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.add("Partner-Code", partnerCode);
		headers.add("Token", token);
		headers.add("Request-Id", traceId);
		headers.add("Signature", genSignature(mapper.writeValueAsString(params)));
		
		return headers;
	}

	
}
