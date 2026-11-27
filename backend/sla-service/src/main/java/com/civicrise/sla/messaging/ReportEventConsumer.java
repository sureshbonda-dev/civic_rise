package com.civicrise.sla.messaging;
import com.civicrise.sla.config.RabbitConfig;
import com.civicrise.sla.service.SlaService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
@Component
public class ReportEventConsumer{
 private final SlaService service;
 public ReportEventConsumer(SlaService service){this.service=service;}
 @RabbitListener(queues=RabbitConfig.QUEUE)
 public void receive(ReportEvent e){
  if(e==null||e.reportId()==null)return;
  if("REPORT_CREATED".equals(e.eventType()))service.created(e);
  else if("REPORT_STATUS_CHANGED".equals(e.eventType()))service.statusChanged(e);
 }
}
