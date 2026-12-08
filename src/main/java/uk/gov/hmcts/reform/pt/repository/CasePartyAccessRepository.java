package uk.gov.hmcts.reform.pt.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uk.gov.hmcts.reform.pt.entity.CasePartyAccessEntity;

import java.util.List;
import java.util.Optional;

public interface CasePartyAccessRepository extends JpaRepository<CasePartyAccessEntity, Long> {

    Optional<CasePartyAccessEntity> findByPtCaseIdAndPartyId(Long ptCaseId, Long partyId);

    List<CasePartyAccessEntity> findAllByPtCaseCaseReference(Long caseReference);
}
