package com.barfstore.notification.channel.impl;

import com.barfstore.notification.channel.NotificationChannel;
import com.barfstore.notification.config.MailConfig;
import com.barfstore.notification.dto.NotificationPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailNotificationChannel implements NotificationChannel {

  private static final Logger log = LoggerFactory.getLogger(EmailNotificationChannel.class);

  private final JavaMailSender mailSender;
  private final MailConfig mailConfig;

  public EmailNotificationChannel(JavaMailSender mailSender, MailConfig mailConfig) {
    this.mailSender = mailSender;
    this.mailConfig = mailConfig;
  }

  @Override
  public void send(NotificationPayload payload) {
    try {
      SimpleMailMessage message = new SimpleMailMessage();
      message.setFrom(mailConfig.getFrom());
      message.setTo(payload.recipientEmail());
      message.setSubject(payload.subject());
      message.setText(payload.body());
      mailSender.send(message);
      log.info("Email sent to {} — subject: {}", payload.recipientEmail(), payload.subject());
    } catch (Exception ex) {
      log.error("Failed to send email to {} — reason: {}",
          payload.recipientEmail(), ex.getMessage(), ex);
    }
  }

  @Override
  public String channelName() {
    return "EMAIL";
  }

}
