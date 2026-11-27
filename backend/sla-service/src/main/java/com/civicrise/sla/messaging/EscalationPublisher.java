package com.civicrise.sla.messaging;
import com.civicrise.sla.config.RabbitConfig;
import com.civicrise.sla.model.SlaRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
@Component
public class EscalationPublisher{
 private static final Logger log=LoggerFactory.getLogger(EscalationPublisher.class);
 private final RabbitTemplate template;
 public EscalationPublisher(RabbitTemplate template){this.template=template;}
 public boolean publish(SlaRecord s){
  var e=new EscalationEvent("REPORT_ESCALATED",s.reportId(),s.reporterId(),s.category(),s.reportStatus(),
   s.dueAt(),s.lastEscalatedAt(),s.escalationLevel(),s.escalatedTo());
  try{template.convertAndSend(RabbitConfig.EXCHANGE,"report.escalated",e);return true;}
  catch(AmqpException ex){log.error("Cannot publish report escalation {}",s.reportId(),ex);return false;}
 }
}
