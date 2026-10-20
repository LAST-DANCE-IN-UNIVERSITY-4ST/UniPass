package vn.unipass.clearing.adapter.persistence.repository;

import java.util.OptionalInt;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.adapter.persistence.entity.StaffEntity;
import vn.unipass.clearing.application.port.StaffStore;
import vn.unipass.clearing.domain.model.AuditStamp;

/** StaffStore over JPA. Source: docs/database/01-iam-rbac.md §4.2. */
@Component
public class JpaStaffStore implements StaffStore {

    private final StaffJpaRepository repository;

    /** Wires the Spring Data repository. Source: 01 §4.2. */
    public JpaStaffStore(StaffJpaRepository repository) {
        this.repository = repository;
    }

    /** Organization of a staff member. Source: 01 §4.2, Q34. */
    @Override
    public OptionalInt findOrganizationId(UUID staffId) {
        return repository.findById(staffId)
                .map(s -> OptionalInt.of(s.getOrganizationId()))
                .orElse(OptionalInt.empty());
    }

    /** Id of a seeded organization by code. Source: SPECS P2. */
    @Override
    public OptionalInt findOrganizationIdByCode(String organizationCode) {
        return repository.findOrganizationIdByCode(organizationCode)
                .map(OptionalInt::of)
                .orElse(OptionalInt.empty());
    }

    /** Inserts the staff row. Source: 01 §4.2, UP-IAM-03. */
    @Override
    public void create(StaffProfile p, AuditStamp stamp) {
        repository.save(new StaffEntity(p.staffId(), p.organizationId(), p.staffCode(), p.fullName(), p.email(),
                p.jobTitle(), p.active(), stamp.at(), stamp.actor()));
    }
}
