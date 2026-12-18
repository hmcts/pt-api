package uk.gov.hmcts.reform.pt.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyRole;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.domain.State;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.entity.projection.ApplicationSummary;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.reform.pt.ccd.domain.PartyRole.APPLICANT;
import static uk.gov.hmcts.reform.pt.ccd.domain.State.PendingDisposal;

class CasePartyRepositoryTest extends AbstractRepositoryTest<CasePartyRepository> {

    @PersistenceContext
    private EntityManager entityManager;

    private final PTCaseRepository ptCaseRepository;

    @Autowired
    protected CasePartyRepositoryTest(
        CasePartyRepository repository,
        PTCaseRepository ptCaseRepository
    ) {
        super(repository);
        this.ptCaseRepository = ptCaseRepository;
    }

    @Test
    @DisplayName("Should return case party associated with a case reference")
    void findFirstByPtCaseCaseReferenceReturnsCaseParty() {
        long caseReference = 1234567890123456L;
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .caseReference(caseReference)
            .build();
        ptCaseRepository.save(ptCase);

        CasePartyEntity party = CasePartyEntity.builder()
            .firstName("FirstName")
            .ptCase(ptCase)
            .build();
        repository.save(party);

        Optional<CasePartyEntity> result = repository.findFirstByPtCaseCaseReference(caseReference);

        assertThat(result).isPresent();
        assertThat(result.get().getFirstName()).isEqualTo("FirstName");
    }

    @Test
    @DisplayName("Should return case parties linked to an IDAM user")
    void findAllByIdamId_returnsList() {
        UUID idamId = UUID.randomUUID();
        saveCaseParty(1234567890123456L, idamId, APPLICANT);

        List<CasePartyEntity> result = repository.findAllByIdamId(idamId);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getIdamId()).isEqualTo(idamId);
    }

    @Test
    @DisplayName("Should return the user's case party for a case reference")
    void findByIdamIdAndCaseReference_returnsEntity_whenExists() {
        UUID idamId = UUID.randomUUID();
        long caseReference = 1234567890123456L;

        saveCaseParty(caseReference, idamId, APPLICANT);

        insertCcdCase(caseReference, "AWAITING_SUBMISSION_TO_HMCTS");

        Optional<CasePartyEntity> result = repository.findByIdamIdAndCaseReference(caseReference, idamId);

        assertThat(result).isPresent();
        assertThat(result.get().getPtCase().getCaseReference()).isEqualTo(caseReference);
        assertThat(result.get().getExtraSupportRequired()).isEqualTo(YesOrNo.YES);
        assertThat(result.get().getExtraSupportRequiredDetails()).isEqualTo("Help");
    }

    @Test
    @DisplayName("Should return application summaries for active cases and exclude cases pending disposal")
    void findActiveApplicationsByIdamId_bindsProjectionAndExcludesPendingDisposal() {
        UUID idamId = UUID.randomUUID();
        long activeReference = 1234567890123456L;
        long disposingReference = 9876543210987654L;
        LocalDateTime submittedDate = LocalDateTime.of(2026, 3, 1, 10, 0);

        PTCaseEntity activeCase = saveCaseParty(activeReference, idamId, APPLICANT);
        saveCaseParty(disposingReference, idamId, APPLICANT);
        activeCase.setApplicationSubmittedDate(submittedDate);
        ptCaseRepository.save(activeCase);

        insertCcdCase(activeReference, "AWAITING_SUBMISSION_TO_HMCTS");
        insertCcdCase(disposingReference, "PendingDisposal");

        List<ApplicationSummary> result =
            repository.findActiveApplicationsByIdamId(idamId, List.of(PendingDisposal.name()));

        assertThat(result).hasSize(1);
        ApplicationSummary summary = result.getFirst();
        assertThat(summary.getCaseReference()).isEqualTo(activeReference);
        assertThat(summary.getId()).isNotNull();
        assertThat(summary.getCreatedDate()).isNotNull();
        assertThat(summary.getSubmittedDate()).isEqualTo(submittedDate);
        assertThat(summary.getState()).isEqualTo(State.AWAITING_SUBMISSION_TO_HMCTS);
    }

    @Test
    @DisplayName("Should return nothing when the case is pending disposal")
    void findByIdamIdAndCaseReference_returnsEmpty_whenPendingDisposal() {
        UUID idamId = UUID.randomUUID();
        long caseReference = 1234567890123456L;
        saveCaseParty(caseReference, idamId, APPLICANT);
        insertCcdCase(caseReference, "PendingDisposal");

        Optional<CasePartyEntity> result = repository.findByIdamIdAndCaseReference(caseReference, idamId);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should return state that case is in from the db")
    void findStateByCaseReference_returnsCcdState() {
        long caseReference = 1234567890123456L;
        insertCcdCase(caseReference, "PENDING_CASE_ISSUED");

        assertThat(repository.findStateByCaseReference(caseReference)).contains("PENDING_CASE_ISSUED");
    }

    private PTCaseEntity saveCaseParty(long caseReference, UUID idamId, PartyRole role) {
        PTCaseEntity ptCase = ptCaseRepository.save(PTCaseEntity.builder()
            .caseReference(caseReference)
            .build());
        repository.save(CasePartyEntity.builder()
            .ptCase(ptCase)
            .casePartyRole(role)
            .idamId(idamId)
            .extraSupportRequired(YesOrNo.YES)
            .extraSupportRequiredDetails("Help")
            .build());
        return ptCase;
    }

    private void insertCcdCase(long reference, String state) {
        entityManager.createNativeQuery(
            "INSERT INTO ccd.case_data "
                + "(reference, id, version, case_revision, security_classification, "
                + " jurisdiction, case_type_id, state, data) "
                + "VALUES (?1, ?1, 1, 1, 'PUBLIC'::ccd.securityclassification, "
                + " 'PT', 'PT', ?2, '{}'::jsonb)"
        )
            .setParameter(1, reference)
            .setParameter(2, state)
            .executeUpdate();
        entityManager.flush();
    }
}
