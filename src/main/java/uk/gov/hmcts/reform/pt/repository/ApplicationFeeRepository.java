package uk.gov.hmcts.reform.pt.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uk.gov.hmcts.reform.pt.entity.ApplicationFeeEntity;

import java.util.Optional;

public interface ApplicationFeeRepository extends JpaRepository<ApplicationFeeEntity, Long> {

    Optional<ApplicationFeeEntity> findByRequestReference(String requestReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from ApplicationFeeEntity f where f.requestReference = :requestReference")
    Optional<ApplicationFeeEntity> findByRequestReferenceForUpdate(@Param("requestReference") String requestReference);

    Optional<ApplicationFeeEntity> findByExternalReference(String externalReference);
}
