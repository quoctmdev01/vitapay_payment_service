package vn.paytech.provider.gateway.service;

import java.util.List;

import vn.paytech.provider.gateway.entity.TemplateSetting;


public interface TemplateSettingService {
    List<TemplateSetting> getAllTemplateSettings();
    TemplateSetting saveTemplateSetting(TemplateSetting templateSetting);
    TemplateSetting getTemplateSettingById(Long id);
    void deleteTemplateSettingById(Long id);
    List<TemplateSetting> findTemplateSettingsByConditions(Long templateId, String paymentMethod, Long amount, String status);
}

