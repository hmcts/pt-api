package uk.gov.hmcts.reform.pt.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.pt.ccd.domain.State;
import uk.gov.hmcts.reform.pt.dto.ApplicationDto;
import uk.gov.hmcts.reform.pt.dto.EnrichedApplicationDto;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.CasePropertyAddressEntity;
import uk.gov.hmcts.reform.pt.entity.CasePropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.entity.TenancyDetailsEntity;
import uk.gov.hmcts.reform.pt.exception.CaseNotFoundException;
import uk.gov.hmcts.reform.pt.exception.InvalidCaseReferenceException;
import uk.gov.hmcts.reform.pt.repository.CasePartyRepository;
import uk.gov.hmcts.reform.pt.entity.projection.ApplicationSummary;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.pt.ccd.domain.TenancyType.ASSURED_PERIODIC_TENANCY;
import static uk.gov.hmcts.reform.pt.service.CaseApplicationService.APPLICANT_EXCLUDED_STATES;
import static uk.gov.hmcts.reform.pt.service.CaseApplicationService.RESPONDENT_EXCLUDED_STATES;

@ExtendWith(MockitoExtension.class)
class CaseApplicationServiceTest {

    private static final long CASE_REFERENCE = 1234567890123456L;

    @Mock
    private CasePartyRepository casePartyRepository;

    @InjectMocks
    private CaseApplicationService applicationService;

    /**
     * Stand-in for the projection Spring Data proxies from the native query result.
     */
    private record Summary(
        Long id,
        long caseReference,
        LocalDateTime createdDate,
        LocalDateTime submittedDate,
        State state
    ) implements ApplicationSummary {
        @Override
        public Long getId() {
            return id;
        }

        @Override
        public long getCaseReference() {
            return caseReference;
        }

        @Override
        public LocalDateTime getCreatedDate() {
            return createdDate;
        }

        @Override
        public LocalDateTime getSubmittedDate() {
            return submittedDate;
        }

        @Override
        public State getState() {
            return state;
        }
    }

    @Test
    @DisplayName("Should get applications where the user is the applicant")
    void getApplicantApplicationsForUser() {
        UUID userId = UUID.randomUUID();
        LocalDateTime created = LocalDateTime.of(2026, 1, 2, 3, 4);
        LocalDateTime submitted = LocalDateTime.of(2026, 1, 5, 6, 7);

        when(casePartyRepository.findActiveApplicationsByIdamId(userId, APPLICANT_EXCLUDED_STATES))
            .thenReturn(List.of(
                new Summary(1L, CASE_REFERENCE, created, submitted, State.AWAITING_SUBMISSION_TO_HMCTS)));

        List<ApplicationDto> result = applicationService.getCasesForUser(userId);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getCaseReference()).isEqualTo(CASE_REFERENCE);
        assertThat(result.getFirst().getCreatedDate()).isEqualTo(created);
        assertThat(result.getFirst().getSubmittedOn()).isEqualTo(submitted);
        assertThat(result.getFirst().getState()).isEqualTo(State.AWAITING_SUBMISSION_TO_HMCTS);

        verify(casePartyRepository).findActiveApplicationsByIdamId(userId, APPLICANT_EXCLUDED_STATES);
        verifyNoMoreInteractions(casePartyRepository);
    }

    @Test
    @DisplayName("Should get applications where the user is the respondent")
    void getRespondentApplicationsForUser() {
        UUID userId = UUID.randomUUID();
        LocalDateTime created = LocalDateTime.of(2026, 1, 2, 3, 4);
        LocalDateTime submitted = LocalDateTime.of(2026, 1, 5, 6, 7);

        when(casePartyRepository.findRespondentApplicationsByIdamId(userId, RESPONDENT_EXCLUDED_STATES))
            .thenReturn(List.of(
                new Summary(1L, CASE_REFERENCE, created, submitted, State.PENDING_CASE_ISSUED)));

        List<ApplicationDto> result = applicationService.getRespondentCasesForUser(userId);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getCaseReference()).isEqualTo(CASE_REFERENCE);
        assertThat(result.getFirst().getCreatedDate()).isEqualTo(created);
        assertThat(result.getFirst().getSubmittedOn()).isEqualTo(submitted);
        assertThat(result.getFirst().getState()).isEqualTo(State.PENDING_CASE_ISSUED);

        verify(casePartyRepository).findRespondentApplicationsByIdamId(userId, RESPONDENT_EXCLUDED_STATES);
        verifyNoMoreInteractions(casePartyRepository);
    }

    @Test
    @DisplayName("Should get application by case reference")
    void getApplicationByCaseReference() {
        UUID userId = UUID.randomUUID();
        CasePartyEntity caseParty = createApplicantCaseParty(CASE_REFERENCE, userId);

        when(casePartyRepository.findByIdamIdAndCaseReference(CASE_REFERENCE, userId))
            .thenReturn(Optional.of(caseParty));
        when(casePartyRepository.findStateByCaseReference(CASE_REFERENCE))
            .thenReturn(Optional.of("AWAITING_SUBMISSION_TO_HMCTS"));

        EnrichedApplicationDto result = applicationService.getCaseByCaseReference(CASE_REFERENCE, userId);

        assertThat(result.getCaseReference()).isEqualTo(CASE_REFERENCE);
        assertThat(result.getTenancyType()).isEqualTo(ASSURED_PERIODIC_TENANCY);
        assertThat(result.getState()).isEqualTo(State.AWAITING_SUBMISSION_TO_HMCTS);

        verify(casePartyRepository).findByIdamIdAndCaseReference(CASE_REFERENCE, userId);
        verify(casePartyRepository).findStateByCaseReference(CASE_REFERENCE);
        verifyNoMoreInteractions(casePartyRepository);
    }

    @Test
    @DisplayName("Should throw InvalidCaseReferenceException when case reference is zero")
    void getApplicationByCaseReferenceInvalidCaseReference() {
        UUID userId = UUID.randomUUID();
        assertThatThrownBy(() -> applicationService.getCaseByCaseReference(0L, userId))
            .isInstanceOf(InvalidCaseReferenceException.class)
            .hasMessage("Invalid case reference: 0");

        verifyNoMoreInteractions(casePartyRepository);
    }

    @Test
    @DisplayName("Should throw CaseNotFoundException when case reference does not exist")
    void getApplicationByCaseReferenceCaseNotFound() {
        UUID userId = UUID.randomUUID();
        when(casePartyRepository.findByIdamIdAndCaseReference(eq(CASE_REFERENCE), any()))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.getCaseByCaseReference(CASE_REFERENCE, userId))
            .isInstanceOf(CaseNotFoundException.class)
            .hasMessage("No case found with reference " + CASE_REFERENCE);

        verify(casePartyRepository).findByIdamIdAndCaseReference(eq(CASE_REFERENCE), any());
        verifyNoMoreInteractions(casePartyRepository);
    }

    private CasePartyEntity createApplicantCaseParty(long caseReference, UUID userId) {
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .caseReference(caseReference)
            .propertyAddress(CasePropertyAddressEntity.builder().postcode("AB12 3CD").build())
            .casePropertyDetails(CasePropertyDetailsEntity.builder()
                .tenancyDetails(TenancyDetailsEntity.builder().tenancyType(ASSURED_PERIODIC_TENANCY).build())
                .build())
            .build();

        return CasePartyEntity.builder()
            .firstName("FirstName")
            .lastName("LastName")
            .emailAddress("test@test.com")
            .ptCase(ptCase)
            .idamId(userId)
            .build();
    }
}
