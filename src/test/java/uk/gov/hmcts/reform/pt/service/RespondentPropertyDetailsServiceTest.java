package uk.gov.hmcts.reform.pt.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordResponse;
import uk.gov.hmcts.reform.pt.entity.CasePropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.entity.RespondentPropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.repository.RespondentPropertyDetailsRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RespondentPropertyDetailsServiceTest {

    @Mock
    private RespondentPropertyDetailsRepository respondentPropertyDetailsRepository;

    @Mock
    private CasePropertyDetailsService casePropertyDetailsService;

    @InjectMocks
    private RespondentPropertyDetailsService respondentPropertyDetailsService;

    @Test
    @DisplayName("Should create new respondent property details entity when none exists")
    void updateLandlordResponseCreatesNew() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder().build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCaseEntity)).thenReturn(casePropertyDetails);

        LandlordResponse landlordResponse = LandlordResponse.builder()
            .respondToTenantAnswersAboutTenancyDetails(YesOrNo.YES)
            .respondToTenantAnswersAboutTenancyDetailsDescription("Tenancy started in March, not January")
            .respondToTenantAnswersAboutPropertyDetails(YesOrNo.YES)
            .respondToTenantAnswersAboutPropertyDetailsDescription("The property has two bedrooms, not three")
            .agreeWithRentProposedByTenant(YesOrNo.NO)
            .landlordProposedRentAmountAndReasons("950 a month, in line with similar flats nearby")
            .respondToTribunalAboutTenantExperiencingHardshipAnswers(YesOrNo.YES)
            .tenantsAnswersExperiencingHardshipResponse("The tenant has recently had a pay rise")
            .decisionWithoutHearing(YesOrNo.NO)
            .decisionWithoutHearingReason("The tenant's account of the repairs is disputed")
            .landlordAddressCorrect(YesOrNo.YES)
            .build();

        respondentPropertyDetailsService.updateLandlordResponse(landlordResponse, ptCaseEntity);

        ArgumentCaptor<RespondentPropertyDetailsEntity> captor =
            ArgumentCaptor.forClass(RespondentPropertyDetailsEntity.class);
        verify(respondentPropertyDetailsRepository).save(captor.capture());
        RespondentPropertyDetailsEntity saved = captor.getValue();

        assertThat(saved.getCasePropertyDetails()).isEqualTo(casePropertyDetails);
        assertThat(casePropertyDetails.getRespondentPropertyDetails()).isEqualTo(saved);
        assertThat(saved.getRespondToTenantAnswersAboutTenancyDetails()).isEqualTo(YesOrNo.YES);
        assertThat(saved.getRespondToTenantAnswersAboutTenancyDetailsDescription())
            .isEqualTo("Tenancy started in March, not January");
        assertThat(saved.getRespondToTenantAnswersAboutPropertyDetails()).isEqualTo(YesOrNo.YES);
        assertThat(saved.getRespondToTenantAnswersAboutPropertyDetailsDescription())
            .isEqualTo("The property has two bedrooms, not three");
        assertThat(saved.getAgreeWithRentProposedByTenant()).isEqualTo(YesOrNo.NO);
        assertThat(saved.getLandlordProposedRentAmountAndReasons())
            .isEqualTo("950 a month, in line with similar flats nearby");
        assertThat(saved.getRespondToTribunalAboutTenantExperiencingHardshipAnswers()).isEqualTo(YesOrNo.YES);
        assertThat(saved.getTenantsAnswersExperiencingHardshipResponse())
            .isEqualTo("The tenant has recently had a pay rise");
        assertThat(saved.getLandlordAddressCorrect()).isEqualTo(YesOrNo.YES);
        assertThat(casePropertyDetails.getDecisionWithoutHearing()).isEqualTo(YesOrNo.NO);
        assertThat(casePropertyDetails.getDecisionWithoutHearingReason())
            .isEqualTo("The tenant's account of the repairs is disputed");
    }

    @Test
    @DisplayName("Should update existing respondent property details entity when one exists")
    void updateLandlordResponseUpdatesExisting() {
        RespondentPropertyDetailsEntity existing = RespondentPropertyDetailsEntity.builder()
            .respondToTenantAnswersAboutTenancyDetails(YesOrNo.NO)
            .respondToTenantAnswersAboutTenancyDetailsDescription("Old description")
            .respondToTenantAnswersAboutPropertyDetails(YesOrNo.YES)
            .respondToTenantAnswersAboutPropertyDetailsDescription("Old property description")
            .landlordAddressCorrect(YesOrNo.YES)
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .respondentPropertyDetails(existing)
            .decisionWithoutHearing(YesOrNo.YES)
            .decisionWithoutHearingReason("Old hearing reason")
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCaseEntity)).thenReturn(casePropertyDetails);

        LandlordResponse landlordResponse = LandlordResponse.builder()
            .respondToTenantAnswersAboutTenancyDetails(YesOrNo.YES)
            .respondToTenantAnswersAboutTenancyDetailsDescription("Updated description")
            .respondToTenantAnswersAboutPropertyDetails(YesOrNo.NO)
            .respondToTenantAnswersAboutPropertyDetailsDescription("")
            .decisionWithoutHearing(YesOrNo.NO)
            .decisionWithoutHearingReason("Updated hearing reason")
            .landlordAddressCorrect(YesOrNo.NO)
            .build();

        respondentPropertyDetailsService.updateLandlordResponse(landlordResponse, ptCaseEntity);

        verify(respondentPropertyDetailsRepository).save(existing);
        assertThat(existing.getCasePropertyDetails()).isEqualTo(casePropertyDetails);
        assertThat(existing.getRespondToTenantAnswersAboutTenancyDetails()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getRespondToTenantAnswersAboutTenancyDetailsDescription())
            .isEqualTo("Updated description");
        assertThat(existing.getRespondToTenantAnswersAboutPropertyDetails()).isEqualTo(YesOrNo.NO);
        assertThat(existing.getRespondToTenantAnswersAboutPropertyDetailsDescription()).isEmpty();
        assertThat(existing.getLandlordAddressCorrect()).isEqualTo(YesOrNo.NO);
        assertThat(casePropertyDetails.getDecisionWithoutHearing()).isEqualTo(YesOrNo.NO);
        assertThat(casePropertyDetails.getDecisionWithoutHearingReason()).isEqualTo("Updated hearing reason");
    }

    @Test
    @DisplayName("Should clear the hearing reason when the answer changes from no to yes")
    void updateLandlordResponseClearsReasonWhenAnswerBecomesYes() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .respondentPropertyDetails(RespondentPropertyDetailsEntity.builder().build())
            .decisionWithoutHearing(YesOrNo.NO)
            .decisionWithoutHearingReason("A hearing is needed to question the tenant")
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCaseEntity)).thenReturn(casePropertyDetails);

        respondentPropertyDetailsService.updateLandlordResponse(
            LandlordResponse.builder().decisionWithoutHearing(YesOrNo.YES).build(), ptCaseEntity);

        assertThat(casePropertyDetails.getDecisionWithoutHearing()).isEqualTo(YesOrNo.YES);
        assertThat(casePropertyDetails.getDecisionWithoutHearingReason()).isNull();
    }

    @Test
    @DisplayName("Should clear the proposed rent and reasons when the answer changes from no to yes")
    void updateLandlordResponseClearsProposedRentWhenAnswerBecomesYes() {
        RespondentPropertyDetailsEntity existing = RespondentPropertyDetailsEntity.builder()
            .agreeWithRentProposedByTenant(YesOrNo.NO)
            .landlordProposedRentAmountAndReasons("950 a month, in line with similar flats nearby")
            .build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .respondentPropertyDetails(existing)
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCaseEntity)).thenReturn(casePropertyDetails);

        respondentPropertyDetailsService.updateLandlordResponse(
            LandlordResponse.builder()
                .agreeWithRentProposedByTenant(YesOrNo.YES)
                .landlordProposedRentAmountAndReasons("Sent by mistake")
                .build(),
            ptCaseEntity);

        assertThat(existing.getAgreeWithRentProposedByTenant()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getLandlordProposedRentAmountAndReasons()).isNull();
    }

    @Test
    @DisplayName("Should clear the hardship response when the answer changes from yes to no")
    void updateLandlordResponseClearsHardshipResponseWhenAnswerBecomesNo() {
        RespondentPropertyDetailsEntity existing = RespondentPropertyDetailsEntity.builder()
            .respondToTribunalAboutTenantExperiencingHardshipAnswers(YesOrNo.YES)
            .tenantsAnswersExperiencingHardshipResponse("The tenant has recently had a pay rise")
            .build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .respondentPropertyDetails(existing)
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCaseEntity)).thenReturn(casePropertyDetails);

        respondentPropertyDetailsService.updateLandlordResponse(
            LandlordResponse.builder()
                .respondToTribunalAboutTenantExperiencingHardshipAnswers(YesOrNo.NO)
                .tenantsAnswersExperiencingHardshipResponse("Sent by mistake")
                .build(),
            ptCaseEntity);

        assertThat(existing.getRespondToTribunalAboutTenantExperiencingHardshipAnswers()).isEqualTo(YesOrNo.NO);
        assertThat(existing.getTenantsAnswersExperiencingHardshipResponse()).isNull();
    }

    @Test
    @DisplayName("Should leave existing values untouched when the response fields are null")
    void updateLandlordResponseKeepsExistingValuesWhenNull() {
        RespondentPropertyDetailsEntity existing = RespondentPropertyDetailsEntity.builder()
            .respondToTenantAnswersAboutTenancyDetails(YesOrNo.YES)
            .respondToTenantAnswersAboutTenancyDetailsDescription("Existing description")
            .respondToTenantAnswersAboutPropertyDetails(YesOrNo.YES)
            .respondToTenantAnswersAboutPropertyDetailsDescription("Existing property description")
            .agreeWithRentProposedByTenant(YesOrNo.NO)
            .landlordProposedRentAmountAndReasons("Existing proposed rent and reasons")
            .landlordAddressCorrect(YesOrNo.NO)
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .respondentPropertyDetails(existing)
            .decisionWithoutHearing(YesOrNo.YES)
            .decisionWithoutHearingReason("Existing hearing reason")
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCaseEntity)).thenReturn(casePropertyDetails);

        respondentPropertyDetailsService.updateLandlordResponse(LandlordResponse.builder().build(), ptCaseEntity);

        verify(respondentPropertyDetailsRepository).save(existing);
        assertThat(existing.getRespondToTenantAnswersAboutTenancyDetails()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getRespondToTenantAnswersAboutTenancyDetailsDescription())
            .isEqualTo("Existing description");
        assertThat(existing.getRespondToTenantAnswersAboutPropertyDetails()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getRespondToTenantAnswersAboutPropertyDetailsDescription())
            .isEqualTo("Existing property description");
        assertThat(existing.getAgreeWithRentProposedByTenant()).isEqualTo(YesOrNo.NO);
        assertThat(existing.getLandlordProposedRentAmountAndReasons()).isEqualTo("Existing proposed rent and reasons");
        assertThat(existing.getLandlordAddressCorrect()).isEqualTo(YesOrNo.NO);
        assertThat(casePropertyDetails.getDecisionWithoutHearing()).isEqualTo(YesOrNo.YES);
        assertThat(casePropertyDetails.getDecisionWithoutHearingReason()).isEqualTo("Existing hearing reason");
    }
}
