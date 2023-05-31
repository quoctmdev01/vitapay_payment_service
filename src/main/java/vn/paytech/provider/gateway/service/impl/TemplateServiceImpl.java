package vn.paytech.provider.gateway.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.Template;
import vn.paytech.provider.gateway.repository.TemplateRepository;
import vn.paytech.provider.gateway.service.TemplateService;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TemplateServiceImpl implements TemplateService {

    private final TemplateRepository templateRepository;

    @Autowired
    public TemplateServiceImpl(TemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @Override
    public List<Template> getAllTemplates() {
        return templateRepository.findAll();
    }

    @Override
    public Template getTemplateById(Long id) {
        return templateRepository.findById(id).orElse(null);
    }

    @Override
    public Template createTemplate(Template template) {
        template.setCreateDate(LocalDateTime.now());
        template.setUpdateDate(LocalDateTime.now());
        return templateRepository.save(template);
    }

    @Override
    public Template updateTemplate(Template template) {
        Template existingTemplate = templateRepository.findById(template.getId()).orElse(null);
        if (existingTemplate != null) {
            existingTemplate.setName(template.getName());
            existingTemplate.setDescription(template.getDescription());
            existingTemplate.setStatus(template.getStatus());
            existingTemplate.setUpdateDate(LocalDateTime.now());
            return templateRepository.save(existingTemplate);
        }
        return null;
    }

    @Override
    public void deleteTemplate(Long id) {
        templateRepository.deleteById(id);
    }
}
