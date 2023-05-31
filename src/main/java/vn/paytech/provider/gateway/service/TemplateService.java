package vn.paytech.provider.gateway.service;

import java.util.List;

import vn.paytech.provider.gateway.entity.Template;


public interface TemplateService {
    List<Template> getAllTemplates();

    Template getTemplateById(Long id);

    Template createTemplate(Template template);

    Template updateTemplate(Template template);

    void deleteTemplate(Long id);
}
