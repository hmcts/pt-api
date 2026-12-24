package uk.gov.hmcts.reform.pt.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;

import java.util.Optional;

public interface PTCaseRepository extends JpaRepository<PTCaseEntity, Long> {
    Optional<PTCaseEntity> findByCaseReference(long caseReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from PTCaseEntity c where c.caseReference = :caseReference")
    Optional<PTCaseEntity> findByCaseReferenceForUpdate(@Param("caseReference") long caseReference);

    Optional<PTCaseEntity> findByApplicationFeeId(long applicationFeeId);
}
