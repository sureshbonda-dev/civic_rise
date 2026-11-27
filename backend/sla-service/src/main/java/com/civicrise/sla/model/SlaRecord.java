package com.civicrise.sla.model;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document(collection="report_slas")
public record SlaRecord(@Id String id,@Indexed(unique=true) String reportId,String reporterId,String category,
 String reportStatus,Instant createdAt,Instant dueAt,State state,int escalationLevel,String escalatedTo,
 Instant lastEscalatedAt,Instant completedAt){
 public enum State{ACTIVE,OVERDUE,COMPLETED}
 public SlaRecord withStatus(String s){return new SlaRecord(id,reportId,reporterId,category,s,createdAt,dueAt,state,escalationLevel,escalatedTo,lastEscalatedAt,completedAt);}
 public SlaRecord complete(String s,Instant t){return new SlaRecord(id,reportId,reporterId,category,s,createdAt,dueAt,State.COMPLETED,escalationLevel,escalatedTo,lastEscalatedAt,t);}
 public SlaRecord reopen(String s,Instant t,Instant due){return new SlaRecord(id,reportId,reporterId,category,s,t,due,State.ACTIVE,0,null,null,null);}
 public SlaRecord escalate(int level,String authority,Instant t){return new SlaRecord(id,reportId,reporterId,category,reportStatus,createdAt,dueAt,State.OVERDUE,level,authority,t,completedAt);}
}
