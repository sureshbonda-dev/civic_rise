package com.civicrise.notification.config;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
public class RabbitConfig{
 public static final String EXCHANGE="civicrise.events",QUEUE="notification.events";
 @Bean TopicExchange civicriseEventsExchange(){return new TopicExchange(EXCHANGE,true,false);}
 @Bean Queue notificationQueue(){return QueueBuilder.durable(QUEUE).build();}
 @Bean Binding createdBinding(Queue notificationQueue,TopicExchange civicriseEventsExchange){return BindingBuilder.bind(notificationQueue).to(civicriseEventsExchange).with("report.created");}
 @Bean Binding statusBinding(Queue notificationQueue,TopicExchange civicriseEventsExchange){return BindingBuilder.bind(notificationQueue).to(civicriseEventsExchange).with("report.status.changed");}
 @Bean Binding escalationBinding(Queue notificationQueue,TopicExchange civicriseEventsExchange){return BindingBuilder.bind(notificationQueue).to(civicriseEventsExchange).with("report.escalated");}
 @Bean MessageConverter rabbitMessageConverter(){return new JacksonJsonMessageConverter();}
}
