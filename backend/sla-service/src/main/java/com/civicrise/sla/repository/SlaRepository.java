package com.civicrise.sla.repository;
import java.util.List;
import java.util.Optional;
import com.civicrise.sla.model.SlaRecord;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface SlaRepository extends MongoRepository<SlaRecord,String>{
 Optional<SlaRecord> findByReportId(String reportId);
 List<SlaRecord> findByStateIn(List<SlaRecord.State> states);
}
