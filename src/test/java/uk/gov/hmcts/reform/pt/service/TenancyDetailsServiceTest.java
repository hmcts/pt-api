package uk.gov.hmcts.reform.pt.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.domain.RentDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PropertyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyAgreementDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyType;
import uk.gov.hmcts.reform.pt.ccd.domain.YesNoNotSure;
import uk.gov.hmcts.reform.pt.entity.CasePropertyAddressEntity;
import uk.gov.hmcts.reform.pt.entity.CasePropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.entity.TenancyDetailsEntity;
import uk.gov.hmcts.reform.pt.repository.TenancyDetailsRepository;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenancyDetailsServiceTest {

    @Mock
    private TenancyDetailsRepository tenancyDetailsRepository;

    @Mock
    private CasePropertyDetailsService casePropertyDetailsService;

    @InjectMocks
    private TenancyDetailsService tenancyDetailsService;

    @Test
    @DisplayName("Should return existing TenancyDetailsEntity if it exists")
    void getTenancyDetailsOrCreateIfNotExistsWhenExists() {
        long caseReference = 1234567890123456L;
        PTCaseEntity ptCase = PTCaseEntity.builder().caseReference(caseReference).build();
        TenancyType tenancyType = TenancyType.ASSURED_PERIODIC_TENANCY;
        TenancyDetailsEntity existingTenancyDetails = TenancyDetailsEntity.builder().tenancyType(tenancyType).build();

        when(tenancyDetailsRepository.findFirstByTenancyTypeAndCasePropertyDetails_PtCase_CaseReference(
            tenancyType, caseReference))
            .thenReturn(Optional.of(existingTenancyDetails));

        TenancyDetailsEntity result =
            tenancyDetailsService.getTenancyDetailsOrCreateIfNotExists(tenancyType, ptCase);

        assertThat(result).isEqualTo(existingTenancyDetails);
        verify(tenancyDetailsRepository).findFirstByTenancyTypeAndCasePropertyDetails_PtCase_CaseReference(
            tenancyType, caseReference);
        verify(tenancyDetailsRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should create new TenancyDetailsEntity if it does not exist")
    void getTenancyDetailsOrCreateIfNotExistsWhenNotExists() {
        long caseReference = 1234567890123456L;
        PTCaseEntity ptCase = PTCaseEntity.builder().caseReference(caseReference).build();
        TenancyType tenancyType = TenancyType.ASSURED_PERIODIC_TENANCY;

        when(tenancyDetailsRepository.findFirstByTenancyTypeAndCasePropertyDetails_PtCase_CaseReference(
            tenancyType, caseReference))
            .thenReturn(Optional.empty());
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder().build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);
        when(tenancyDetailsRepository.save(any(TenancyDetailsEntity.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        TenancyDetailsEntity result =
            tenancyDetailsService.getTenancyDetailsOrCreateIfNotExists(tenancyType, ptCase);

        assertThat(result.getTenancyType()).isEqualTo(tenancyType);
        verify(tenancyDetailsRepository).findFirstByTenancyTypeAndCasePropertyDetails_PtCase_CaseReference(
            tenancyType, caseReference);
        verify(tenancyDetailsRepository).save(any(TenancyDetailsEntity.class));
    }

    @Test
    @DisplayName("Should create TenancyDetailsEntity")
    void createTenancyDetails() {
        long caseReference = 1234567890123456L;
        PTCaseEntity ptCase = PTCaseEntity.builder().caseReference(caseReference).build();
        TenancyType tenancyType = TenancyType.ASSURED_PERIODIC_TENANCY;
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder().build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);
        when(tenancyDetailsRepository.save(any(TenancyDetailsEntity.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        TenancyDetailsEntity result = tenancyDetailsService.createTenancyDetails(tenancyType, ptCase);

        assertThat(result.getTenancyType()).isEqualTo(tenancyType);
        assertThat(result.getCasePropertyDetails()).isEqualTo(casePropertyDetails);
        assertThat(casePropertyDetails.getTenancyDetails()).isEqualTo(result);
        verify(tenancyDetailsRepository).save(any(TenancyDetailsEntity.class));
    }

    @Test
    @DisplayName("Should update existing TenancyDetailsEntity with property details")
    void updateWithPropertyDetailsWhenExists() {
        TenancyDetailsEntity existing = TenancyDetailsEntity.builder().build();
        CasePropertyAddressEntity propertyAddress = CasePropertyAddressEntity.builder().build();
        PTCaseEntity ptCase = PTCaseEntity.builder().propertyAddress(propertyAddress).build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .tenancyDetails(existing)
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        PropertyDetails details = PropertyDetails.builder()
            .otherFacilitiesAvailable(YesOrNo.YES)
            .otherFacilitiesDetails("Parking")
            .furnitureProvidedInTenancy(YesOrNo.YES)
            .furnitureProvidedInTenancyDetails("Bed, Wardrobe")
            .additionalServicesProvidedInTenancy(YesOrNo.NO)
            .additionalServicesProvidedInTenancyDetails("None")
            .landlordRepairsDetails("Boiler repair")
            .tenantRepairsDetails("Fixed shelf")
            .anyTenantsMadePropertyRepairs(YesNoNotSure.YES)
            .tenantsPropertyRepairsDetails("Repaired a window")
            .build();

        tenancyDetailsService.updateWithPropertyDetails(ptCase, details);

        verify(tenancyDetailsRepository).save(existing);
        assertThat(existing.getCasePropertyAddress()).isEqualTo(propertyAddress);
        assertThat(existing.getOtherFacilitiesAvailable()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getOtherFacilitiesDetails()).isEqualTo("Parking");
        assertThat(existing.getFurnitureProvidedInTenancy()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getFurnitureProvidedInTenancyDetails()).isEqualTo("Bed, Wardrobe");
        assertThat(existing.getAdditionalServicesProvidedInTenancy()).isEqualTo(YesOrNo.NO);
        assertThat(existing.getAdditionalServicesProvidedInTenancyDetails()).isNull();
        assertThat(existing.getLandlordRepairsDetails()).isEqualTo("Boiler repair");
        assertThat(existing.getTenantRepairsDetails()).isEqualTo("Fixed shelf");
        assertThat(existing.getAnyTenantsMadePropertyRepairs()).isEqualTo(YesNoNotSure.YES);
        assertThat(existing.getTenantsPropertyRepairsDetails()).isEqualTo("Repaired a window");
    }

    @Test
    @DisplayName("Should clear details when parent answers change to No")
    void updateWithPropertyDetailsClearsDetailsWhenAnswersChangeToNo() {
        TenancyDetailsEntity existing = TenancyDetailsEntity.builder()
            .otherFacilitiesAvailable(YesOrNo.YES)
            .otherFacilitiesDetails("Previous facilities")
            .furnitureProvidedInTenancy(YesOrNo.YES)
            .furnitureProvidedInTenancyDetails("Previous furniture")
            .additionalServicesProvidedInTenancy(YesOrNo.YES)
            .additionalServicesProvidedInTenancyDetails("Previous services")
            .anyTenantsMadePropertyRepairs(YesNoNotSure.YES)
            .tenantsPropertyRepairsDetails("Previous repairs")
            .build();
        PTCaseEntity ptCase = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity
            .builder()
            .tenancyDetails(existing)
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        PropertyDetails details = PropertyDetails.builder()
            .otherFacilitiesAvailable(YesOrNo.NO)
            .furnitureProvidedInTenancy(YesOrNo.NO)
            .additionalServicesProvidedInTenancy(YesOrNo.NO)
            .anyTenantsMadePropertyRepairs(YesNoNotSure.NO)
            .build();

        tenancyDetailsService.updateWithPropertyDetails(ptCase, details);

        verify(tenancyDetailsRepository).save(existing);
        assertThat(existing.getOtherFacilitiesAvailable()).isEqualTo(YesOrNo.NO);
        assertThat(existing.getOtherFacilitiesDetails()).isNull();
        assertThat(existing.getFurnitureProvidedInTenancy()).isEqualTo(YesOrNo.NO);
        assertThat(existing.getFurnitureProvidedInTenancyDetails()).isNull();
        assertThat(existing.getAdditionalServicesProvidedInTenancy()).isEqualTo(YesOrNo.NO);
        assertThat(existing.getAdditionalServicesProvidedInTenancyDetails()).isNull();
        assertThat(existing.getAnyTenantsMadePropertyRepairs()).isEqualTo(YesNoNotSure.NO);
        assertThat(existing.getTenantsPropertyRepairsDetails()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = YesNoNotSure.class, names = {"NO", "NOT_SURE"})
    void updateWithPropertyDetailsClearsTenantRepairsWhenNotYes(YesNoNotSure answer) {
        TenancyDetailsEntity existing = TenancyDetailsEntity.builder()
            .tenantsPropertyRepairsDetails("Previous repairs")
            .build();
        PTCaseEntity ptCase = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity
            .builder()
            .tenancyDetails(existing)
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        PropertyDetails details = PropertyDetails.builder()
            .anyTenantsMadePropertyRepairs(answer)
            .tenantsPropertyRepairsDetails("New repairs")
            .build();

        tenancyDetailsService.updateWithPropertyDetails(ptCase, details);

        assertThat(existing.getTenantsPropertyRepairsDetails()).isNull();
        verify(tenancyDetailsRepository).save(existing);
    }

    @Test
    @DisplayName("Should keep details when the answers are missing")
    void updateWithPropertyDetailsKeepsDetailsWhenAnswersMissing() {
        TenancyDetailsEntity existing = TenancyDetailsEntity.builder()
            .otherFacilitiesAvailable(YesOrNo.YES)
            .otherFacilitiesDetails("Previous facilities")
            .furnitureProvidedInTenancy(YesOrNo.YES)
            .furnitureProvidedInTenancyDetails("Previous furniture")
            .additionalServicesProvidedInTenancy(YesOrNo.YES)
            .additionalServicesProvidedInTenancyDetails("Previous services")
            .anyTenantsMadePropertyRepairs(YesNoNotSure.YES)
            .tenantsPropertyRepairsDetails("Previous repairs")
            .build();
        PTCaseEntity ptCase = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity
            .builder()
            .tenancyDetails(existing)
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        PropertyDetails details = PropertyDetails.builder().addressLine1("1 Test Street").build();

        tenancyDetailsService.updateWithPropertyDetails(ptCase, details);

        verify(tenancyDetailsRepository).save(existing);
        assertThat(existing.getOtherFacilitiesDetails()).isEqualTo("Previous facilities");
        assertThat(existing.getFurnitureProvidedInTenancyDetails()).isEqualTo("Previous furniture");
        assertThat(existing.getAdditionalServicesProvidedInTenancyDetails()).isEqualTo("Previous services");
        assertThat(existing.getTenantsPropertyRepairsDetails()).isEqualTo("Previous repairs");
    }

    @Test
    void updateWithPropertyDetailsPreservesTenantRepairsWhenYesAndDetailsMissing() {
        TenancyDetailsEntity existing = TenancyDetailsEntity.builder()
            .tenantsPropertyRepairsDetails("Previous repairs")
            .build();
        PTCaseEntity ptCase = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity
            .builder()
            .tenancyDetails(existing)
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        PropertyDetails details = PropertyDetails.builder().anyTenantsMadePropertyRepairs(YesNoNotSure.YES).build();
        tenancyDetailsService.updateWithPropertyDetails(ptCase, details);

        assertThat(existing.getTenantsPropertyRepairsDetails()).isEqualTo("Previous repairs");
        verify(tenancyDetailsRepository).save(existing);
    }

    @Test
    @DisplayName("Should create and save TenancyDetailsEntity with property details when list is empty")
    void updateWithPropertyDetailsWhenEmpty() {
        PTCaseEntity ptCase = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder().build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        PropertyDetails details = PropertyDetails.builder()
            .otherFacilitiesAvailable(YesOrNo.NO)
            .landlordRepairsDetails("Roof leak")
            .build();

        tenancyDetailsService.updateWithPropertyDetails(ptCase, details);

        ArgumentCaptor<TenancyDetailsEntity> captor = ArgumentCaptor.forClass(TenancyDetailsEntity.class);
        verify(tenancyDetailsRepository).save(captor.capture());
        TenancyDetailsEntity saved = captor.getValue();

        assertThat(saved.getCasePropertyDetails()).isEqualTo(casePropertyDetails);
        assertThat(casePropertyDetails.getTenancyDetails()).isEqualTo(saved);
        assertThat(saved.getOtherFacilitiesAvailable()).isEqualTo(YesOrNo.NO);
        assertThat(saved.getLandlordRepairsDetails()).isEqualTo("Roof leak");
    }

    @Test
    @DisplayName("Should update existing TenancyDetailsEntity with rent details")
    void updateWithRentDetailsWhenExists() {
        TenancyDetailsEntity existing = TenancyDetailsEntity.builder().build();
        PTCaseEntity ptCase = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .tenancyDetails(existing)
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2026, 1, 1);
        LocalDate originalStartDate = LocalDate.of(2024, 1, 1);

        RentDetails details = RentDetails.builder()
            .tribunalPreviouslyDeterminedTenancyRent(YesOrNo.YES)
            .previousTribunalCaseReference("TRIB-123")
            .currentTenancyStartDate(startDate)
            .currentTenancyEndDate(endDate)
            .currentTenancyReplaceOriginalTenancy(YesNoNotSure.YES)
            .originalTenancyStartDate(originalStartDate)
            .build();

        tenancyDetailsService.updateWithRentDetails(ptCase, details);

        verify(tenancyDetailsRepository).save(existing);
        assertThat(existing.getTribunalPreviouslyDeterminedTenancyRent()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getPreviousTribunalCaseReference()).isEqualTo("TRIB-123");
        assertThat(existing.getCurrentTenancyStartDate()).isEqualTo(startDate.atStartOfDay());
        assertThat(existing.getTenancyEndDate()).isEqualTo(endDate.atStartOfDay());
        assertThat(existing.getCurrentTenancyReplaceOriginalTenancy()).isEqualTo(YesNoNotSure.YES);
        assertThat(existing.getOriginalTenancyStartDate()).isEqualTo(originalStartDate.atStartOfDay());
    }

    @Test
    @DisplayName("Should create and save TenancyDetailsEntity with rent details when list is empty")
    void updateWithRentDetailsWhenEmpty() {
        PTCaseEntity ptCase = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder().build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        LocalDate startDate = LocalDate.of(2025, 1, 1);
        RentDetails details = RentDetails.builder()
            .tribunalPreviouslyDeterminedTenancyRent(YesOrNo.NO)
            .currentTenancyStartDate(startDate)
            .build();

        tenancyDetailsService.updateWithRentDetails(ptCase, details);

        ArgumentCaptor<TenancyDetailsEntity> captor = ArgumentCaptor.forClass(TenancyDetailsEntity.class);
        verify(tenancyDetailsRepository).save(captor.capture());
        TenancyDetailsEntity saved = captor.getValue();

        assertThat(saved.getTribunalPreviouslyDeterminedTenancyRent()).isEqualTo(YesOrNo.NO);
        assertThat(saved.getCurrentTenancyStartDate()).isEqualTo(startDate.atStartOfDay());
    }

    @Test
    @DisplayName("Should update existing TenancyDetailsEntity with tenancy agreement details")
    void updateWithTenancyAgreementDetailsWhenExists() {
        TenancyDetailsEntity existing = TenancyDetailsEntity.builder().build();
        PTCaseEntity ptCase = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .tenancyDetails(existing)
            .build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        TenancyAgreementDetails details = TenancyAgreementDetails.builder()
            .copyOfTenancyAgreement(YesOrNo.YES)
            .noTenancyAgreementReason("Reason")
            .build();

        tenancyDetailsService.updateWithTenancyAgreementDetails(ptCase, details);

        verify(tenancyDetailsRepository).save(existing);
        assertThat(existing.getCopyOfTenancyAgreement()).isEqualTo(YesOrNo.YES);
        assertThat(existing.getNoTenancyAgreementReason()).isEqualTo("Reason");
    }

    @Test
    @DisplayName("Should create and save TenancyDetailsEntity with tenancy agreement details when list is empty")
    void updateWithTenancyAgreementDetailsWhenEmpty() {
        PTCaseEntity ptCase = PTCaseEntity.builder().build();
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder().build();
        when(casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCase)).thenReturn(casePropertyDetails);

        TenancyAgreementDetails details = TenancyAgreementDetails.builder()
            .copyOfTenancyAgreement(YesOrNo.NO)
            .noTenancyAgreementReason("No agreement available")
            .build();

        tenancyDetailsService.updateWithTenancyAgreementDetails(ptCase, details);

        ArgumentCaptor<TenancyDetailsEntity> captor = ArgumentCaptor.forClass(TenancyDetailsEntity.class);
        verify(tenancyDetailsRepository).save(captor.capture());
        TenancyDetailsEntity saved = captor.getValue();

        assertThat(saved.getCopyOfTenancyAgreement()).isEqualTo(YesOrNo.NO);
        assertThat(saved.getNoTenancyAgreementReason()).isEqualTo("No agreement available");
    }
}
