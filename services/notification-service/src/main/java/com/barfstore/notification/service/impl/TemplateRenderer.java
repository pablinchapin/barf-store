package com.barfstore.notification.service.impl;

import freemarker.template.Configuration;
import freemarker.template.Template;
import java.io.StringWriter;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class TemplateRenderer {

  private static final Logger log = LoggerFactory.getLogger(TemplateRenderer.class);

  private final Configuration freemarkerConfig;

  public TemplateRenderer(Configuration freemarkerConfig) {
    this.freemarkerConfig = freemarkerConfig;
  }

  public String render(String templateName, Map<String, Object> model) {
    try {
      Template template = freemarkerConfig.getTemplate(templateName);
      StringWriter writer = new StringWriter();
      template.process(model, writer);
      return writer.toString();
    } catch (Exception ex) {
      log.error("Failed to render template {} — reason: {}", templateName, ex.getMessage(), ex);
      throw new RuntimeException("Template rendering failed for: " + templateName, ex);
    }
  }

}