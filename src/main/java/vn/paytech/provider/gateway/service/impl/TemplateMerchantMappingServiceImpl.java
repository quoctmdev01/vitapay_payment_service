package vn.paytech.provider.gateway.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.TemplateMerchantMapping;
import vn.paytech.provider.gateway.repository.TemplateMerchantMappingRepository;
import vn.paytech.provider.gateway.service.TemplateMerchantMappingService;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TemplateMerchantMappingServiceImpl implements TemplateMerchantMappingService {
    private final TemplateMerchantMappingRepository templateMerchantMappingRepository;

    @Autowired
    public TemplateMerchantMappingServiceImpl(TemplateMerchantMappingRepository templateMerchantMappingRepository) {
        this.templateMerchantMappingRepository = templateMerchantMappingRepository;
    }

    @Override
    public List<TemplateMerchantMapping> getAllTemplateMerchantMappings() {
        return templateMerchantMappingRepository.findAll();
    }

    @Override
    public TemplateMerchantMapping saveTemplateMerchantMapping(TemplateMerchantMapping templateMerchantMapping) {
        return templateMerchantMappingRepository.save(templateMerchantMapping);
    }

    @Override
    public TemplateMerchantMapping getTemplateMerchantMappingById(Long id) {
        return templateMerchantMappingRepository.findById(id).orElse(null);
    }

    @Override
    public void deleteTemplateMerchantMappingById(Long id) {
        templateMerchantMappingRepository.deleteById(id);
    }

	@Override
	public List<TemplateMerchantMapping> findByMerchantNameAndStatusAndStartTimeBeforeAndEndTimeAfter(
			String merchantName, String status, LocalDateTime startTimeBefore, LocalDateTime endTimeAfter) {
		return templateMerchantMappingRepository.findByMerchantNameAndStatusAndStartTimeBeforeAndEndTimeAfter(merchantName, status, startTimeBefore, endTimeAfter);
	}

	@Override
	public List<TemplateMerchantMapping> findByMerchantNameAndStartTimeBeforeAndEndTimeAfter(String merchantName,
			LocalDateTime startTimeBefore, LocalDateTime endTimeAfter) {
		return templateMerchantMappingRepository.findByMerchantNameAndStartTimeBeforeAndEndTimeAfter(merchantName, startTimeBefore, endTimeAfter);
	}
}
