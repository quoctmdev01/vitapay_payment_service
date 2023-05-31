package vn.paytech.provider.gateway.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.TemplateSetting;
import vn.paytech.provider.gateway.repository.TemplateSettingRepository;
import vn.paytech.provider.gateway.service.TemplateSettingService;

import java.util.List;

@Service
public class TemplateSettingServiceImpl implements TemplateSettingService {
    private final TemplateSettingRepository templateSettingRepository;

    @Autowired
    public TemplateSettingServiceImpl(TemplateSettingRepository templateSettingRepository) {
        this.templateSettingRepository = templateSettingRepository;
    }

    @Override
    public List<TemplateSetting> getAllTemplateSettings() {
        return templateSettingRepository.findAll();
    }

    @Override
    public TemplateSetting saveTemplateSetting(TemplateSetting templateSetting) {
        return templateSettingRepository.save(templateSetting);
    }

    @Override
    public TemplateSetting getTemplateSettingById(Long id) {
        return templateSettingRepository.findById(id).orElse(null);
    }

    @Override
    public void deleteTemplateSettingById(Long id) {
        templateSettingRepository.deleteById(id);
    }
    
    public List<TemplateSetting> findTemplateSettingsByConditions(Long templateId, String paymentMethod, Long amount, String status) {
        return templateSettingRepository.findByTemplateIdAndPaymentMethodAndMinAmountLessThanEqualAndMaxAmountGreaterThanEqualAndStatus(
                templateId, paymentMethod, amount, amount, status);
    }
}

