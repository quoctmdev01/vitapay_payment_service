package vn.paytech.provider.gateway.client;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.JConstants.Status;
import vn.paytech.provider.gateway.entity.ProductCost;
import vn.paytech.provider.gateway.entity.TemplateMerchantMapping;
import vn.paytech.provider.gateway.entity.TemplateSetting;
import vn.paytech.provider.gateway.service.ProductCostService;
import vn.paytech.provider.gateway.service.ProductPriceService;
import vn.paytech.provider.gateway.service.TemplateMerchantMappingService;
import vn.paytech.provider.gateway.service.TemplateService;
import vn.paytech.provider.gateway.service.TemplateSettingService;

@Slf4j
@Component
@Scope("prototype")
public class PaymentServiceClient {
	
	private final TemplateService templateService;
	private final TemplateSettingService templateSettingService;
	private final TemplateMerchantMappingService templateMerchantMappingService;
	private final ProductCostService productCostService;
	private final ProductPriceService productPriceService;
	
	public PaymentServiceClient(TemplateService templateService, TemplateSettingService templateSettingService, TemplateMerchantMappingService templateMerchantMappingService, ProductCostService productCostService, ProductPriceService productPriceService) {
		this.templateService = templateService;
		this.templateSettingService = templateSettingService;
		this.templateMerchantMappingService = templateMerchantMappingService;
		this.productCostService = productCostService;
		this.productPriceService = productPriceService;
	}
	
	public TemplateSetting getTemplateSettingByChannelAndMethod(String method, Long amount, String channel) {
		Long fee = 0L;
		// tính toán fee
		// 1. tìm cấu hình theo kênh thanh toán
		LocalDateTime now = LocalDateTime.now();
		List<TemplateMerchantMapping> templateMerchantMapping = templateMerchantMappingService
				.findByMerchantNameAndStatusAndStartTimeBeforeAndEndTimeAfter(channel.toUpperCase(),
						Status.ACTIVE.name(), now, now);

		// Tìm TemplateMerchantMapping có priority cao nhất
		Optional<TemplateMerchantMapping> highestPriorityMapping = templateMerchantMapping.stream()
				.max(Comparator.comparingInt(TemplateMerchantMapping::getPriority));

		if (highestPriorityMapping.isPresent()) {
			TemplateMerchantMapping highestPriorityItem = highestPriorityMapping.get();
			// Tồn tại cấu hình theo kênh thanh toán
			// 2. tìm cấu hình theo phí
			List<TemplateSetting> listTemplateSetting = templateSettingService.findTemplateSettingsByConditions(
					highestPriorityItem.getTemplate().getId(), method, amount, Status.ACTIVE.name());

			// tìm TemplateSetting có priority cao nhất
			Optional<TemplateSetting> highestPrioritySetting = listTemplateSetting.stream()
					.max(Comparator.comparingInt(TemplateSetting::getPriorityLevel));

			if (highestPrioritySetting.isPresent()) {
				TemplateSetting templateSetting = highestPrioritySetting.get();
				
				return templateSetting;
			}
		}

		return null;
	}
	
	public Long getFeeFromTemplateSettingForUser(TemplateSetting templateSetting, Long amount) {
		Long fee = 0L;
		
		if(templateSetting != null) {
			// tính phí theo công thức
			double feeDouble = (templateSetting.getTransactionProcessingFee()
					+ (templateSetting.getPaymentFee() * amount) / 100.0) * (templateSetting.getUserFeePercent() / 100.0);
			
			// làm tròn lên
			fee = (long) Math.ceil(feeDouble); 
		}
		
		return fee;
	}
	
	public Long getFeeFromTemplateSettingForMerchant(TemplateSetting templateSetting, Long amount) {
		Long fee = 0L;
		
		if(templateSetting != null) {
			// tính phí theo công thức
			double feeDouble = (templateSetting.getTransactionProcessingFee()
					+ (templateSetting.getPaymentFee() * amount) / 100.0) * (1 - (templateSetting.getUserFeePercent() / 100.0));
			
			// làm tròn lên
			fee = (long) Math.ceil(feeDouble); 
		}
		
		return fee;
	}
	
	public List<ProductCost> getProductCostFromProvider(String providerCode, String productCode) {
		List<ProductCost> productCosts = productCostService.findByProviderCodeAndProductCode(providerCode, productCode);
		
		List<ProductCost> listProductCost = productCosts.stream()
		        .filter(ProductCost::isActive)
		        .collect(Collectors.toList());
		return listProductCost;
		
//		List<ProductCost> highestPriorityProductCostWithStatus = productCosts.stream()
//		        .filter(ProductCost::isActive)
//		        .max(Comparator.comparingInt(ProductCost::getPriority));
		
//		if (highestPriorityProductCostWithStatus.isPresent()) {
//		    ProductCost productCostWithHighestPriorityAndStatus = highestPriorityProductCostWithStatus.get();
//
//		    return productCostWithHighestPriorityAndStatus;
//		}
//		
//		return null;
	}
	
	public List<ProductCost> getProductCostMinMaxBetween(List<ProductCost> productCosts, Long amount) {
		List<ProductCost> listProductCost = productCosts.stream()
	        .filter(pc -> pc.getMin() <= amount && pc.getMax() >= amount)
	        .collect(Collectors.toList());
		
		return listProductCost;
	}
	
	public ProductCost getProductCostHightestPriority(List<ProductCost> productCosts) {
		Optional<ProductCost> highestPriorityProductCostWithStatus = productCosts.stream().max(Comparator.comparingInt(ProductCost::getPriority));
		
		if (highestPriorityProductCostWithStatus.isPresent()) {
		    ProductCost productCostWithHighestPriorityAndStatus = highestPriorityProductCostWithStatus.get();
	
		    return productCostWithHighestPriorityAndStatus;
		}
		
		return null;
	}
	
}
