package com.civicrise.sla.config;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
public class RabbitConfig{
 public static final String EXCHANGE="civicrise.events", QUEUE="sla.report.events";
 @Bean TopicExchange civicriseEventsExchange(){return new TopicExchange(EXCHANGE,true,false);}
 @Bean Queue slaReportQueue(){return QueueBuilder.durable(QUEUE).build();}
 @Bean Binding createdBinding(Queue slaReportQueue,TopicExchange civicriseEventsExchange){return BindingBuilder.bind(slaReportQueue).to(civicriseEventsExchange).with("report.created");}
 @Bean Binding statusBinding(Queue slaReportQueue,TopicExchange civicriseEventsExchange){return BindingBuilder.bind(slaReportQueue).to(civicriseEventsExchange).with("report.status.changed");}
 @Bean MessageConverter rabbitMessageConverter(){return new JacksonJsonMessageConverter();}
}
