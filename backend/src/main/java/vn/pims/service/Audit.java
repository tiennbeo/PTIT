package vn.pims.service;

import lombok.extern.log4j.Log4j2;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.pims.entity.AuditLog;
import vn.pims.model.Actor;
import vn.pims.repository.AuditLogRepository;

@Log4j2
@Service
@RequiredArgsConstructor
public class Audit {
    private final AuditLogRepository logs;


    public void log(
            Actor a,
            String action,
            String entity,
            long id,
            String details
    ) {
        // Mỗi bước nghiệp vụ ghi audit đều có một dòng log; không ghi nội dung chi tiết do người dùng nhập.
        log.info("Bước nghiệp vụ: {} {}#{} bởi user {}", action, entity, id, a == null ? "system" : a.id);
        AuditLog l = new AuditLog();
        l.setActorId(a == null ? null : a.id);
        l.setAction(action);
        l.setEntityType(entity);
        l.setEntityId(id);
        l.setDetails(details);
        logs.save(l);
    }
}
