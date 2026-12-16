package uk.gov.hmcts.reform.pt.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.domain.Frequency;
import uk.gov.hmcts.reform.pt.ccd.domain.HearingPropertyInspectionDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PropertyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PropertyType;
import uk.gov.hmcts.reform.pt.ccd.domain.RentDetails;
import uk.gov.hmcts.reform.pt.entity.CasePropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.repository.CasePropertyDetailsRepository;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CasePropertyDetailsServiceTest {

    @Mock
    private CasePropertyDetailsRepository casePropertyDetailsRepository;

    @InjectMocks
    private CasePropertyDetailsService casePropertyDetailsService;

    @Test
    @DisplayName("Should update existing entity and clear details that don't match their answer")
    void updateWithPropertyDetailsWhenExists() {
        CasePropertyDetailsEntity existing = CasePropertyDetailsEntity.builder().build();
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .casePropertyDetails(existing)
            .build();

        PropertyDetails details = PropertyDetails.builder()
            .propertyType(PropertyType.FLAT)
            .rentingFlatDetails("Top floor flat")
            .rentingRoomDetails("Room 1")
            .otherMethodRentingDetails("Other method")
            .propertyFloorPlanAvailable(YesOrNo.YES)
            .floorPlanManualDetails("Manual plan")
            .indoorFeatures("Central heating")
            .sharePropertyWithLandlord(YesOrNo.NO)
            .sharePropertyWithLandlordDetails("No sharing")
            .build();

        casePropertyDetailsService.updateWithPropertyDetails(ptCase, details);

        verify(casePropertyDetailsRepository).save(existing);
        assertThat(existing.getPtCase()).isEqualTo(ptCase);
        assertThat(existing.getTypeOfPropertyRenting()).isEqualTo(PropertyType.FLAT);
        assertThat(existing.getRentingFlatDetails()).isEqualTo("Top floor flat");
        assertThat(existing.getRentingRoomDetails()).isNull();
        assertThat(existing.getOtherMethodOfRentDetails()).isNull();
        assertThat(existing.getPropertyFloorPlanAvailable()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getFloorplanManualDetails()).isNull();
        assertThat(existing.getPropertyIndoorFeatures()).isEqualTo("Central heating");
        assertThat(existing.getSharePropertyWithLandlord()).isEqualTo(YesOrNo.NO);
        assertThat(existing.getSharePropertyWithLandlordDetails()).isNull();
    }

    @Test
    @DisplayName("Should clear details when parent answers change")
    void updateWithPropertyDetailsClearsDetailsWhenAnswersChange() {
        CasePropertyDetailsEntity existing = CasePropertyDetailsEntity.builder()
            .typeOfPropertyRenting(PropertyType.OTHER)
            .rentingFlatDetails("Previous flat details")
            .rentingRoomDetails("Previous room details")
            .otherMethodOfRentDetails("Previous other details")
            .propertyFloorPlanAvailable(YesOrNo.NO)
            .floorplanManualDetails("Previous layout")
            .sharePropertyWithLandlord(YesOrNo.YES)
            .sharePropertyWithLandlordDetails("Previous sharing details")
            .build();
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .casePropertyDetails(existing)
            .build();

        PropertyDetails details = PropertyDetails.builder()
            .propertyType(PropertyType.TERRACED_HOUSE)
            .propertyFloorPlanAvailable(YesOrNo.YES)
            .sharePropertyWithLandlord(YesOrNo.NO)
            .build();

        casePropertyDetailsService.updateWithPropertyDetails(ptCase, details);

        verify(casePropertyDetailsRepository).save(existing);
        assertThat(existing.getTypeOfPropertyRenting()).isEqualTo(PropertyType.TERRACED_HOUSE);
        assertThat(existing.getRentingFlatDetails()).isNull();
        assertThat(existing.getRentingRoomDetails()).isNull();
        assertThat(existing.getOtherMethodOfRentDetails()).isNull();
        assertThat(existing.getPropertyFloorPlanAvailable()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getFloorplanManualDetails()).isNull();
        assertThat(existing.getSharePropertyWithLandlord()).isEqualTo(YesOrNo.NO);
        assertThat(existing.getSharePropertyWithLandlordDetails()).isNull();
    }

    @Test
    @DisplayName("Should keep details when the answers are missing")
    void updateWithPropertyDetailsKeepsDetailsWhenAnswersMissing() {
        CasePropertyDetailsEntity existing = CasePropertyDetailsEntity.builder()
            .typeOfPropertyRenting(PropertyType.OTHER)
            .otherMethodOfRentDetails("Previous other details")
            .propertyFloorPlanAvailable(YesOrNo.NO)
            .floorplanManualDetails("Previous layout")
            .sharePropertyWithLandlord(YesOrNo.YES)
            .sharePropertyWithLandlordDetails("Previous sharing details")
            .build();
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .casePropertyDetails(existing)
            .build();

        PropertyDetails details = PropertyDetails.builder().addressLine1("1 Test Street").build();

        casePropertyDetailsService.updateWithPropertyDetails(ptCase, details);

        verify(casePropertyDetailsRepository).save(existing);
        assertThat(existing.getOtherMethodOfRentDetails()).isEqualTo("Previous other details");
        assertThat(existing.getFloorplanManualDetails()).isEqualTo("Previous layout");
        assertThat(existing.getSharePropertyWithLandlordDetails()).isEqualTo("Previous sharing details");
    }

    @Test
    @DisplayName("Should create and save new CasePropertyDetailsEntity with property details when list is empty")
    void updateWithPropertyDetailsWhenEmpty() {
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .build();

        PropertyDetails details = PropertyDetails.builder()
            .propertyType(PropertyType.TERRACED_HOUSE)
            .propertyFloorPlanAvailable(YesOrNo.NO)
            .build();

        casePropertyDetailsService.updateWithPropertyDetails(ptCase, details);

        ArgumentCaptor<CasePropertyDetailsEntity> captor = ArgumentCaptor.forClass(CasePropertyDetailsEntity.class);
        verify(casePropertyDetailsRepository).save(captor.capture());
        CasePropertyDetailsEntity saved = captor.getValue();

        assertThat(saved.getPtCase()).isEqualTo(ptCase);
        assertThat(saved.getTypeOfPropertyRenting()).isEqualTo(PropertyType.TERRACED_HOUSE);
        assertThat(saved.getPropertyFloorPlanAvailable()).isEqualTo(YesOrNo.NO);
    }

    @Test
    @DisplayName("Should update existing CasePropertyDetailsEntity with rent details")
    void updateWithRentDetailsWhenExists() {
        CasePropertyDetailsEntity existing = CasePropertyDetailsEntity.builder().build();
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .casePropertyDetails(existing)
            .build();

        RentDetails details = RentDetails.builder()
            .rentPaymentFrequency(Frequency.MONTHLY)
            .rentCostWeekly(150d)
            .rentCostFortnightly(300d)
            .rentCostMonthly(600d)
            .rentCostYearly(7200d)
            .rentIncludesCouncilTax(YesOrNo.YES)
            .councilTaxFrequency(Frequency.MONTHLY)
            .councilTaxCostWeekly(25d)
            .councilTaxCostFortnightly(50d)
            .councilTaxCostMonthly(100d)
            .councilTaxCostYearly(1200d)
            .councilTaxFrequencyAndCostDetails("Council tax breakdown")
            .utilitiesPaidFrequency(Frequency.MONTHLY)
            .utilitiesPaidCostWeekly(20d)
            .utilitiesPaidCostFortnightly(40d)
            .utilitiesPaidCostMonthly(80d)
            .utilitiesPaidCostYearly(960d)
            .utilitiesPaidFrequencyAndCostDetails("Utilities breakdown")
            .rentInclusiveOfUtilityCharges(YesOrNo.YES)
            .anyOtherHouseholdManagementCharges(YesOrNo.YES)
            .otherHouseholdManagementChargesDetails("Other charges")
            .additionalRentalServiceChargesVary(YesOrNo.YES)
            .varyingAdditionalRentalServiceChargesDetails("Charge variations")
            .applicantSuggestedMarketRent(1200d)
            .applicantSuggestedMarketRentReasons("Market rate for area")
            .additionalPropertyInfoToConsiderWhenDetermining(YesOrNo.YES)
            .additionalPropertyInfoToConsiderWhenDeterminingDetails("Renovated")
            .build();

        casePropertyDetailsService.updateWithRentDetails(ptCase, details);

        verify(casePropertyDetailsRepository).save(existing);
        assertThat(existing.getRentPaymentFrequency()).isEqualTo(Frequency.MONTHLY);
        assertThat(existing.getRentCostWeekly()).isEqualTo(BigDecimal.valueOf(150d));
        assertThat(existing.getRentCostFortnightly()).isEqualTo(BigDecimal.valueOf(300d));
        assertThat(existing.getRentCostMonthly()).isEqualTo(BigDecimal.valueOf(600d));
        assertThat(existing.getRentCostYearly()).isEqualTo(BigDecimal.valueOf(7200d));
        assertThat(existing.getRentIncludesCouncilTax()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getCouncilTaxFrequency()).isEqualTo(Frequency.MONTHLY);
        assertThat(existing.getCouncilTaxCostWeekly()).isEqualTo(BigDecimal.valueOf(25d));
        assertThat(existing.getCouncilTaxCostFortnightly()).isEqualTo(BigDecimal.valueOf(50d));
        assertThat(existing.getCouncilTaxCostMonthly()).isEqualTo(BigDecimal.valueOf(100d));
        assertThat(existing.getCouncilTaxCostYearly()).isEqualTo(BigDecimal.valueOf(1200d));
        assertThat(existing.getCouncilTaxFrequencyAndCostDetails()).isEqualTo("Council tax breakdown");
        assertThat(existing.getUtilitiesPaidFrequency()).isEqualTo(Frequency.MONTHLY);
        assertThat(existing.getUtilitiesCostWeekly()).isEqualTo(BigDecimal.valueOf(20d));
        assertThat(existing.getUtilitiesCostFortnightly()).isEqualTo(BigDecimal.valueOf(40d));
        assertThat(existing.getUtilitiesCostMonthly()).isEqualTo(BigDecimal.valueOf(80d));
        assertThat(existing.getUtilitiesCostYearly()).isEqualTo(BigDecimal.valueOf(960d));
        assertThat(existing.getUtilitiesFrequencyAndCostDetails()).isEqualTo("Utilities breakdown");
        assertThat(existing.getRentInclusiveOfUtilityCharges()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getOtherHouseholdManagementCharges()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getOtherHouseholdManagementChargesDetails()).isEqualTo("Other charges");
        assertThat(existing.getAdditionalRentalServiceChargesVary()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getVaryingAdditionalRentalServiceChargesDetails()).isEqualTo("Charge variations");
    }

    @Test
    @DisplayName("Should create and save new CasePropertyDetailsEntity with rent details when empty")
    void updateWithRentDetailsWhenEmpty() {
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .build();

        RentDetails details = RentDetails.builder()
            .rentPaymentFrequency(Frequency.WEEKLY)
            .rentCostWeekly(200d)
            .applicantSuggestedMarketRent(950d)
            .applicantSuggestedMarketRentFrequency(Frequency.MONTHLY)
            .applicantSuggestedMarketRentReasons("Reason for rate")
            .additionalPropertyInfoToConsiderWhenDetermining(YesOrNo.NO)
            .build();

        casePropertyDetailsService.updateWithRentDetails(ptCase, details);

        ArgumentCaptor<CasePropertyDetailsEntity> captor = ArgumentCaptor.forClass(CasePropertyDetailsEntity.class);
        verify(casePropertyDetailsRepository).save(captor.capture());
        CasePropertyDetailsEntity saved = captor.getValue();

        assertThat(saved.getRentPaymentFrequency()).isEqualTo(Frequency.WEEKLY);
        assertThat(saved.getRentCostWeekly()).isEqualTo(BigDecimal.valueOf(200d));
        assertThat(saved.getApplicantSuggestedMarketRent()).isEqualTo(BigDecimal.valueOf(950d));
        assertThat(saved.getApplicantSuggestedMarketRentFrequency()).isEqualTo(Frequency.MONTHLY);
        assertThat(saved.getApplicantSuggestedMarketRentFrequencyOther()).isNull();
        assertThat(saved.getApplicantSuggestedMarketRentReasons()).isEqualTo("Reason for rate");
        assertThat(saved.getAdditionalPropertyInfoToConsiderWhenDeterminingRent()).isEqualTo(YesOrNo.NO);
        assertThat(saved.getAdditionalPropertyInfoToConsiderWhenDeterminingRentDetails()).isNull();
    }

    @Test
    @DisplayName("Should create CasePropertyDetailsEntity with hearing and property inspection details when none exist")
    void updateWithPropertyInspectionDetailsCreatesNew() {
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .build();
        HearingPropertyInspectionDetails details = HearingPropertyInspectionDetails.builder()
            .hearingRequested(YesOrNo.NO)
            .reasonHearingRequested("Written representation preferred")
            .agreeToDecisionWithoutInspection(YesOrNo.YES)
            .noDecisionWithoutInspectionReason("No inspection required")
            .build();

        casePropertyDetailsService.updateWithPropertyInspectionDetails(ptCase, details);

        ArgumentCaptor<CasePropertyDetailsEntity> captor = ArgumentCaptor.forClass(CasePropertyDetailsEntity.class);
        verify(casePropertyDetailsRepository).save(captor.capture());
        CasePropertyDetailsEntity saved = captor.getValue();

        assertThat(saved.getPtCase()).isEqualTo(ptCase);
        assertThat(saved.getDecisionWithoutHearing()).isEqualTo(YesOrNo.NO);
        assertThat(saved.getDecisionWithoutHearingReason()).isEqualTo("Written representation preferred");
        assertThat(saved.getAgreeToDecisionWithoutInspection()).isEqualTo(YesOrNo.YES);
        assertThat(saved.getNoDecisionWithoutInspectionReason()).isEqualTo("No inspection required");
    }

    @Test
    @DisplayName("Should update existing CasePropertyDetailsEntity with hearing and property inspection details")
    void updateWithPropertyInspectionDetailsWhenExists() {
        CasePropertyDetailsEntity existing = CasePropertyDetailsEntity.builder()
            .agreeToDecisionWithoutInspection(YesOrNo.NO)
            .noDecisionWithoutInspectionReason("Old reason")
            .build();
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .casePropertyDetails(existing)
            .build();
        HearingPropertyInspectionDetails details = HearingPropertyInspectionDetails.builder()
            .hearingRequested(YesOrNo.YES)
            .reasonHearingRequested("Need a hearing")
            .agreeToDecisionWithoutInspection(YesOrNo.YES)
            .noDecisionWithoutInspectionReason("Updated reason")
            .build();

        casePropertyDetailsService.updateWithPropertyInspectionDetails(ptCase, details);

        verify(casePropertyDetailsRepository).save(existing);
        assertThat(existing.getPtCase()).isEqualTo(ptCase);
        assertThat(existing.getDecisionWithoutHearing()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getDecisionWithoutHearingReason()).isEqualTo("Need a hearing");
        assertThat(existing.getAgreeToDecisionWithoutInspection()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getNoDecisionWithoutInspectionReason()).isEqualTo("Updated reason");
    }

    @Test
    @DisplayName("Should reuse the same CasePropertyDetailsEntity across updates to a case without one")
    void updatesReuseNewlyCreatedCasePropertyDetails() {
        PTCaseEntity ptCase = PTCaseEntity.builder().build();

        casePropertyDetailsService.updateWithPropertyDetails(
            ptCase,
            PropertyDetails.builder().propertyType(PropertyType.FLAT).build()
        );

        ArgumentCaptor<CasePropertyDetailsEntity> captor = ArgumentCaptor.forClass(CasePropertyDetailsEntity.class);
        verify(casePropertyDetailsRepository, times(1)).save(captor.capture());
        CasePropertyDetailsEntity casePropertyDetails = ptCase.getCasePropertyDetails();

        assertThat(captor.getAllValues()).containsOnly(casePropertyDetails);
        assertThat(casePropertyDetails.getPtCase()).isEqualTo(ptCase);
        assertThat(casePropertyDetails.getTypeOfPropertyRenting()).isEqualTo(PropertyType.FLAT);
    }
}
