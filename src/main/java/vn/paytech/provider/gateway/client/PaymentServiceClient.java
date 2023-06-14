package vn.paytech.provider.gateway.client;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.JConstants.Status;
//import vn.paytech.provider.gateway.entity.ProductCost;
import vn.paytech.provider.gateway.entity.TemplateMerchantMapping;
import vn.paytech.provider.gateway.entity.TemplateSetting;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.io.Rest;
import vn.paytech.provider.gateway.io.TemplateSettingVO;
//import vn.paytech.provider.gateway.service.ProductCostService;
//import vn.paytech.provider.gateway.service.ProductPriceService;
import vn.paytech.provider.gateway.service.TemplateMerchantMappingService;
import vn.paytech.provider.gateway.service.TemplateService;
import vn.paytech.provider.gateway.service.TemplateSettingService;
import vn.paytech.provider.gateway.utils.DateUtils;

@Slf4j
@Component
@Scope("prototype")
public class PaymentServiceClient extends BaseServiceClient {
	
	@Autowired
	@Value("${payment-service.api.baseUrl}")
	private String paymentServiceBaseUrl;
	
	private final TemplateService templateService;
	private final TemplateSettingService templateSettingService;
	private final TemplateMerchantMappingService templateMerchantMappingService;
//	private final ProductCostService productCostService;
//	private final ProductPriceService productPriceService;
	
	public PaymentServiceClient(
			RestTemplate restTemplate,
			Environment env, 
			ObjectMapper mapper, 
			TemplateService templateService, 
			TemplateSettingService templateSettingService, 
			TemplateMerchantMappingService templateMerchantMappingService 
//			ProductCostService productCostService,
//			ProductPriceService productPriceService
			) {
		super(restTemplate, env, mapper);
		this.templateService = templateService;
		this.templateSettingService = templateSettingService;
		this.templateMerchantMappingService = templateMerchantMappingService;
//		this.productCostService = productCostService;
//		this.productPriceService = productPriceService;
	}
	
	public TemplateSettingVO getTemplateSettingByChannelAndMethod(String method, Long amount, String channel) {
		Long fee = 0L;
		// tính toán fee
		// 1. tìm cấu hình theo kênh thanh toán
		LocalDateTime now = LocalDateTime.now();
		
		TemplateMerchantMapping highestPriorityMapping = getHighestPriorityMappingMerchant(channel, now);
		
		if(highestPriorityMapping == null) {
			throw new RestException("404","Không lấy được template_merchant_mapping");
//			return null;
		}

		// Tồn tại cấu hình theo kênh thanh toán
		// 2. tìm cấu hình theo phí
		List<TemplateSetting> listTemplateSetting = templateSettingService.findTemplateSettingsByConditions(
				highestPriorityMapping.getTemplate().getId(), method, amount);
		
		if(listTemplateSetting.size() < 1) {
			throw new RestException("404","Không lấy được template_settings");
		}
		
		List<TemplateSetting> activeTemplateSettings = listTemplateSetting.stream()
		        .filter(mapping -> mapping.getStatus().equals(Status.ACTIVE.name()))
		        .collect(Collectors.toList());
		
		if(activeTemplateSettings.size() < 1) {
			throw new RestException("404","Không có template_settings nào đang ACTIVE");
		}

		// tìm TemplateSetting có priority cao nhất
		Optional<TemplateSetting> highestPrioritySetting = activeTemplateSettings.stream()
				.max(Comparator.comparingInt(TemplateSetting::getPriorityLevel));

		if (highestPrioritySetting.isPresent()) {
			TemplateSetting templateSetting = highestPrioritySetting.get();
			
			if(!templateSetting.getTemplate().getStatus().equals(Status.ACTIVE.name())) {
				log.info("Template `{} - {}` không ACTIVE", templateSetting.getTemplate().getId(), templateSetting.getTemplate().getName());
				throw new RestException("404", "Không tìm thấy template_setting");
			}
			
			TemplateSettingVO templateSettingVO = templateSetting.getVO();
			templateSettingVO.setTemplateMerchantMapping(highestPriorityMapping);
			
			return templateSettingVO;
		}

		log.info("Không tìm thấy template_setting nào có priority cao nhất");
		return null;
	}
	
	public TemplateMerchantMapping getHighestPriorityMappingMerchant(String channel, LocalDateTime time) {
		List<TemplateMerchantMapping> templateMerchantMapping = templateMerchantMappingService
				.findByMerchantNameAndStartTimeBeforeAndEndTimeAfter(channel.toUpperCase(), time, time);
		
		if(templateMerchantMapping.size() < 1) {
			log.info("Không tìm thấy bất kỳ template_merchant_mapping trong db | channel: {} | time: {}", channel.toUpperCase(), time);
			return null;
		}

		List<TemplateMerchantMapping> activeMerchantMappings = templateMerchantMapping.stream()
		        .filter(mapping -> mapping.getStatus().equals(Status.ACTIVE.name()))
		        .collect(Collectors.toList());
		
		if(activeMerchantMappings.size() < 1) {
			log.info("Không tìm thấy ACTIVE template_merchant_mapping nào");
			return null;
		}
		
		// Tìm TemplateMerchantMapping có priority cao nhất
		Optional<TemplateMerchantMapping> highestPriorityMapping = activeMerchantMappings.stream()
				.max(Comparator.comparingInt(TemplateMerchantMapping::getPriority));
		
		if (highestPriorityMapping.isPresent()) {
			return highestPriorityMapping.get();
		}
		
		log.info("Không lấy được template_merchant_mapping có priotity cao nhất");
		return null;
	}
	
	public Long getFeeFromTemplateSettingForUser(TemplateSettingVO templateSettingVO, Long amount) {
		Long fee = 0L;
		
		if(templateSettingVO != null) {
			// tính phí theo công thức
			double feeDouble = (templateSettingVO.getTransactionProcessingFee()
					+ (templateSettingVO.getPaymentFee() * amount) / 100.0) * (templateSettingVO.getUserFeePercent() / 100.0);
			
			// làm tròn lên
			fee = (long) Math.ceil(feeDouble); 
		}
		
		return fee;
	}
	
	public Long getFeeFromTemplateSettingForMerchant(TemplateSettingVO templateSettingVO, Long amount) {
		Long fee = 0L;
		
		if(templateSettingVO != null) {
			// tính phí theo công thức
			double feeDouble = (templateSettingVO.getTransactionProcessingFee()
					+ (templateSettingVO.getPaymentFee() * amount) / 100.0) * (1 - (templateSettingVO.getUserFeePercent() / 100.0));
			
			// làm tròn lên
			fee = (long) Math.ceil(feeDouble); 
		}
		
		return fee;
	}
	
//	public List<ProductCost> getProductCostFromProvider(String providerCode, String productCode) {
//		List<ProductCost> productCosts = productCostService.findByProviderCodeAndProductCode(providerCode, productCode);
//		
//		List<ProductCost> listProductCost = productCosts.stream()
//		        .filter(ProductCost::isActive)
//		        .collect(Collectors.toList());
//		return listProductCost;
//		
////		List<ProductCost> highestPriorityProductCostWithStatus = productCosts.stream()
////		        .filter(ProductCost::isActive)
////		        .max(Comparator.comparingInt(ProductCost::getPriority));
//		
////		if (highestPriorityProductCostWithStatus.isPresent()) {
////		    ProductCost productCostWithHighestPriorityAndStatus = highestPriorityProductCostWithStatus.get();
////
////		    return productCostWithHighestPriorityAndStatus;
////		}
////		
////		return null;
//	}
	
//	public List<ProductCost> getProductCostMinMaxBetween(List<ProductCost> productCosts, Long amount) {
//		List<ProductCost> listProductCost = productCosts.stream()
//	        .filter(pc -> pc.getMin() <= amount && pc.getMax() >= amount)
//	        .collect(Collectors.toList());
//		
//		return listProductCost;
//	}
	
//	public ProductCost getProductCostHightestPriority(List<ProductCost> productCosts) {
//		Optional<ProductCost> highestPriorityProductCostWithStatus = productCosts.stream().max(Comparator.comparingInt(ProductCost::getPriority));
//		
//		if (highestPriorityProductCostWithStatus.isPresent()) {
//		    ProductCost productCostWithHighestPriorityAndStatus = highestPriorityProductCostWithStatus.get();
//	
//		    return productCostWithHighestPriorityAndStatus;
//		}
//		
//		return null;
//	}
	
	public Rest qrCodeVaIPN(String channel, String mappingId, String accountNumber, String accountName, String issuerId, String issuerName, String type, Long amount, String transactionId, String receiveTime, String checksum) {
		HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.add("channel", channel);
        headers.add("requestId", DateUtils.toNow());
        headers.add("accountId", channel);
        headers.add("partnerId", channel);
        headers.add("requestTime", DateUtils.toNow());

        // Tạo MultiValueMap để chứa thông tin request params
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("mappingId", mappingId);
        params.add("accountNumber", accountNumber);
        params.add("accountName", accountName);
        params.add("issuerId", issuerId);
        params.add("issuerName", issuerName);
        params.add("type", type);
        params.add("amount", String.valueOf(amount));
        params.add("transactionId", transactionId);
        params.add("receiveTime", receiveTime);
        params.add("checksum", checksum);

        // Tạo HttpEntity với headers và params
        HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<>(params, headers);
        
        // Thực hiện yêu cầu POST bằng RestTemplate
        String url = paymentServiceBaseUrl + "/api/v1/qrcode-va-ipn"; // Thay thế bằng URL của API bạn muốn gửi yêu cầu đến
        ResponseEntity<Rest> response = restTemplate.exchange(url, HttpMethod.POST, requestEntity, Rest.class);
        
        return response.getBody();
	}
	
}
