package com.civicrise.notification.messaging;
import com.civicrise.notification.config.RabbitConfig;
import com.civicrise.notification.service.NotificationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
@Component
public class NotificationEventConsumer{
 private final NotificationService service;
 public NotificationEventConsumer(NotificationService service){this.service=service;}
 @RabbitListener(queues=RabbitConfig.QUEUE)
 public void receive(IncomingEvent event){service.consume(event);}
}
