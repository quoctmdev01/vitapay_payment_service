package vn.paytech.provider.gateway.service;

import java.time.LocalDateTime;
import java.util.List;

import vn.paytech.provider.gateway.entity.TemplateMerchantMapping;


public interface TemplateMerchantMappingService {
    List<TemplateMerchantMapping> getAllTemplateMerchantMappings();

    TemplateMerchantMapping saveTemplateMerchantMapping(TemplateMerchantMapping templateMerchantMapping);

    TemplateMerchantMapping getTemplateMerchantMappingById(Long id);

    void deleteTemplateMerchantMappingById(Long id);
    
    List<TemplateMerchantMapping> findByMerchantNameAndStatusAndStartTimeBeforeAndEndTimeAfter(String merchantName,
            String status,
            LocalDateTime startTimeBefore,
            LocalDateTime endTimeAfter);
    
    List<TemplateMerchantMapping> findByMerchantNameAndStartTimeBeforeAndEndTimeAfter(String merchantName,
            LocalDateTime startTimeBefore,
            LocalDateTime endTimeAfter);
}

