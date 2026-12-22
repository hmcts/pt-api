package uk.gov.hmcts.reform.pt.mapper;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.domain.ApplicationType;
import uk.gov.hmcts.reform.pt.ccd.domain.DocumentType;
import uk.gov.hmcts.reform.pt.ccd.domain.Frequency;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyRole;
import uk.gov.hmcts.reform.pt.ccd.domain.PropertyType;
import uk.gov.hmcts.reform.pt.ccd.domain.RepresentativeType;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyType;
import uk.gov.hmcts.reform.pt.ccd.domain.YesNoNotSure;
import uk.gov.hmcts.reform.pt.dto.ContactPreferencesDto;
import uk.gov.hmcts.reform.pt.dto.DocumentDto;
import uk.gov.hmcts.reform.pt.dto.EnrichedApplicationDto;
import uk.gov.hmcts.reform.pt.dto.ExtraSupportDto;
import uk.gov.hmcts.reform.pt.dto.HearingInspectionDetailsDto;
import uk.gov.hmcts.reform.pt.dto.HelpWithFeesDto;
import uk.gov.hmcts.reform.pt.dto.LandlordDetailsDto;
import uk.gov.hmcts.reform.pt.dto.LandlordResponseDto;
import uk.gov.hmcts.reform.pt.dto.NoticeOfRentIncreaseDto;
import uk.gov.hmcts.reform.pt.dto.PropertyDetailsDto;
import uk.gov.hmcts.reform.pt.dto.PartyDto;
import uk.gov.hmcts.reform.pt.dto.RentDetailsDto;
import uk.gov.hmcts.reform.pt.dto.TenancyAgreementDto;
import uk.gov.hmcts.reform.pt.dto.TenantDetailsDto;
import uk.gov.hmcts.reform.pt.entity.ApplicationFeeEntity;
import uk.gov.hmcts.reform.pt.entity.CasePartyAddressEntity;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.CasePartyRepresentativeEntity;
import uk.gov.hmcts.reform.pt.entity.CasePropertyAddressEntity;
import uk.gov.hmcts.reform.pt.entity.CasePropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.entity.DocumentEntity;
import uk.gov.hmcts.reform.pt.entity.FeeHelpWithFeesEntity;
import uk.gov.hmcts.reform.pt.entity.NoticeOfRentIncreaseEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.entity.RepresentativeTypeEntity;
import uk.gov.hmcts.reform.pt.entity.RespondentPropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.entity.TenancyDetailsEntity;
import uk.gov.hmcts.reform.pt.exception.CaseNotFoundException;
import uk.gov.hmcts.reform.pt.testsupport.TestFixture;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.gov.hmcts.reform.pt.ccd.domain.State.AWAITING_SUBMISSION_TO_HMCTS;

class ApplicationMapperTest {

    private static final long CASE_REFERENCE = 1234567890123456L;
    private static final ApplicationType APPLICATION_TYPE = ApplicationType.CHALLENGE_RENT_INCREASE;
    private static final TenancyType TENANCY_TYPE = TenancyType.ASSURED_PERIODIC_TENANCY;
    private static final String POSTCODE = "AB12 3CD";
    private static final String FIRST_NAME = "FirstName";
    private static final String LAST_NAME = "LastName";
    private static final String EMAIL = "test@test.com";
    private static final String PHONE_NUMBER = "0123456789";
    private static final String MOBILE_NUMBER = "0712345678";
    private static final String COMPANY_NAME = "Test Company Ltd";
    private static final String REFERENCE_NUMBER = "REF12";
    private static final LocalDateTime CREATED_DATE = LocalDateTime.of(2026, 2, 24, 9, 0);
    private static final String HWF_REFERENCE = "HWF-A1B-23C";

    @Test
    void shouldMapToDtoFromEntity() {
        UUID userId = UUID.randomUUID();
        CasePartyEntity caseParty = fullCaseParty(userId);

        EnrichedApplicationDto result = ApplicationMapper.toEnrichedDto(caseParty, AWAITING_SUBMISSION_TO_HMCTS);

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(expectedDto(userId));
    }

    @Test
    void shouldThrowCaseNotFoundExceptionWhenPtCaseIsNull() {
        CasePartyEntity caseParty = caseParty(
            null,
            null,
            null,
            null
        );
        assertThatThrownBy(() -> ApplicationMapper.toEnrichedDto(caseParty, AWAITING_SUBMISSION_TO_HMCTS))
            .isInstanceOf(CaseNotFoundException.class)
            .hasMessageContaining("Case not found for case party");
    }

    @Test
    void shouldMapContactPreferences() {
        CasePartyEntity caseParty = caseParty(
            null,
            null,
            YesOrNo.YES,
            null
        );

        ContactPreferencesDto result = ApplicationMapper.mapContactPreferences(caseParty);

        assertThat(result.getPhoneNumber()).isEqualTo(PHONE_NUMBER);
        assertThat(result.getTextUpdatesPhoneNumber()).isEqualTo(MOBILE_NUMBER);
        assertThat(result.getContactByText()).isEqualTo(YesOrNo.YES);
    }

    @Test
    void shouldMapContactPreferencesWhenNoPreferences() {
        CasePartyEntity caseParty = caseParty(
            null,
            null,
            null,
            null
        );

        ContactPreferencesDto result = ApplicationMapper.mapContactPreferences(caseParty);

        assertThat(result.getPhoneNumber()).isEqualTo(PHONE_NUMBER);
        assertThat(result.getTextUpdatesPhoneNumber()).isEqualTo(MOBILE_NUMBER);
        assertThat(result.getContactByText()).isNull();
    }

    @Test
    void shouldMapTenantDetails() {
        CasePartyEntity caseParty = caseParty(
            null,
            null,
            null,
            null
        );

        TenantDetailsDto result = ApplicationMapper.mapTenantDetails(caseParty);

        assertThat(result.getFirstName()).isEqualTo(FIRST_NAME);
        assertThat(result.getLastName()).isEqualTo(LAST_NAME);
        assertThat(result.getCompanyName()).isEqualTo(COMPANY_NAME);
        assertThat(result.getReferenceNumberForCommunications()).isEqualTo(REFERENCE_NUMBER);
    }

    @Test
    void shouldMapTenantDetailsWhenFieldsNull() {
        CasePartyEntity caseParty = CasePartyEntity.builder().build();

        TenantDetailsDto result = ApplicationMapper.mapTenantDetails(caseParty);

        assertThat(result.getFirstName()).isNull();
        assertThat(result.getLastName()).isNull();
        assertThat(result.getCompanyName()).isNull();
        assertThat(result.getReferenceNumberForCommunications()).isNull();
    }

    @Test
    void shouldMapExtraSupportDetails() {
        CasePartyEntity caseParty = CasePartyEntity.builder()
            .extraSupportRequired(YesOrNo.YES)
            .extraSupportRequiredDetails("Sign language interpreter")
            .build();

        ExtraSupportDto result = ApplicationMapper.mapExtraSupportDetails(caseParty);

        assertThat(result.getExtraSupportRequired()).isEqualTo(YesOrNo.YES);
        assertThat(result.getExtraSupportRequiredDetails()).isEqualTo("Sign language interpreter");
    }

    @Test
    void shouldMapExtraSupportDetailsWhenNoOrNull() {
        CasePartyEntity casePartyNo = CasePartyEntity.builder()
            .extraSupportRequired(YesOrNo.NO)
            .build();

        ExtraSupportDto resultNo = ApplicationMapper.mapExtraSupportDetails(casePartyNo);
        assertThat(resultNo.getExtraSupportRequired()).isEqualTo(YesOrNo.NO);
        assertThat(resultNo.getExtraSupportRequiredDetails()).isNull();

        CasePartyEntity casePartyNull = CasePartyEntity.builder().build();
        ExtraSupportDto resultNull = ApplicationMapper.mapExtraSupportDetails(casePartyNull);
        assertThat(resultNull.getExtraSupportRequired()).isNull();
        assertThat(resultNull.getExtraSupportRequiredDetails()).isNull();
    }

    @Test
    void shouldMapHearingInspectionDetails() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(
                CasePropertyDetailsEntity.builder()
                    .decisionWithoutHearing(YesOrNo.NO)
                    .decisionWithoutHearingReason("Some reason")
                    .agreeToDecisionWithoutInspection(YesOrNo.YES)
                    .noDecisionWithoutInspectionReason("Some reason")
                    .build()
            )
            .build();

        HearingInspectionDetailsDto result = ApplicationMapper.mapHearingInspectionDetails(ptCaseEntity);

        assertThat(result.getHearingRequested()).isEqualTo(YesOrNo.NO);
        assertThat(result.getReasonHearingRequested()).isEqualTo("Some reason");
        assertThat(result.getAgreeToDecisionWithoutInspection()).isEqualTo(YesOrNo.YES);
        assertThat(result.getNoDecisionWithoutInspectionReason()).isEqualTo("Some reason");
    }

    @Test
    void shouldMapHearingInspectionDetailsWhenNoInspectionDetails() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(
                CasePropertyDetailsEntity.builder()
                    .decisionWithoutHearing(YesOrNo.YES)
                    .decisionWithoutHearingReason("Hearing reason")
                    .build()
            )
            .build();

        HearingInspectionDetailsDto result = ApplicationMapper.mapHearingInspectionDetails(ptCaseEntity);

        assertThat(result.getHearingRequested()).isEqualTo(YesOrNo.YES);
        assertThat(result.getReasonHearingRequested()).isEqualTo("Hearing reason");
        assertThat(result.getAgreeToDecisionWithoutInspection()).isNull();
        assertThat(result.getNoDecisionWithoutInspectionReason()).isNull();
    }

    @Test
    public void shouldMapHearingInspectionDetailsWhenCasePropertyDetails() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .build();

        HearingInspectionDetailsDto result = ApplicationMapper.mapHearingInspectionDetails(ptCaseEntity);

        assertThat(result.getHearingRequested()).isNull();
        assertThat(result.getReasonHearingRequested()).isNull();
        assertThat(result.getAgreeToDecisionWithoutInspection()).isNull();
        assertThat(result.getNoDecisionWithoutInspectionReason()).isNull();
    }

    @Test
    void shouldMapHearingInspectionDetailsWhenFieldsNull() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();

        HearingInspectionDetailsDto result = ApplicationMapper.mapHearingInspectionDetails(ptCaseEntity);

        assertThat(result.getHearingRequested()).isNull();
        assertThat(result.getReasonHearingRequested()).isNull();
        assertThat(result.getAgreeToDecisionWithoutInspection()).isNull();
        assertThat(result.getNoDecisionWithoutInspectionReason()).isNull();
    }

    @Test
    void shouldDefaultPostcodeToEmptyStringWhenNoProperties() {
        PTCaseEntity ptCase = ptCase(null, null);
        CasePartyEntity caseParty = caseParty(
            ptCase,
            null,
            null,
            null
        );
        EnrichedApplicationDto result = ApplicationMapper.toEnrichedDto(caseParty, AWAITING_SUBMISSION_TO_HMCTS);

        assertThat(result.getPostcode()).isEmpty();
    }

    @Test
    void shouldDefaultApplicationTypeToNullWhenNoCasePropertyDetails() {
        PTCaseEntity ptCase = ptCase(propertyAddress(POSTCODE), null);
        ptCase.setCasePropertyDetails(null);
        CasePartyEntity caseParty = caseParty(
            ptCase,
            null,
            null,
            null
        );
        EnrichedApplicationDto result = ApplicationMapper.toEnrichedDto(caseParty, AWAITING_SUBMISSION_TO_HMCTS);

        assertThat(result.getApplicationType()).isNull();
    }

    @Test
    void shouldDefaultApplicantIdamUserIdToNullWhenNoAccessRecords() {
        CasePartyEntity caseParty = caseParty(
            ptCase(propertyAddress(POSTCODE), null),
            null,
            null,
            null
        );
        EnrichedApplicationDto result = ApplicationMapper.toEnrichedDto(caseParty, AWAITING_SUBMISSION_TO_HMCTS);

        assertThat(result.getApplicantIdamUserId()).isNull();
    }

    @Test
    void shouldMapNoticeOfRentIncreaseDetails() {
        DocumentEntity rentNoticeDoc = TestFixture.newDocumentEntity("rent_notice",
                                                                     DocumentType.NEW_RENT_INCREASE_NOTICE);
        DocumentEntity invalidNoticeDoc = TestFixture.newDocumentEntity("invalid_notice",
                                                                        DocumentType.NOTICE_NOT_LEGALLY_VALID_EVIDENCE);
        DocumentEntity hardshipDoc = TestFixture.newDocumentEntity("hardship",
                                                                   DocumentType.HARDSHIP_EVIDENCE);

        NoticeOfRentIncreaseEntity noticeOfRentIncrease = NoticeOfRentIncreaseEntity.builder()
            .receivedLandlordNoticeProposingNewRent(YesOrNo.YES)
            .noUploadOfNoticeProposingNewRentReason("Paper copy only")
            .noticeLegallyValid(YesOrNo.NO)
            .noticeNotLegallyValidReason("Incorrect notice period")
            .rentIncreaseToCauseHardship(YesOrNo.YES)
            .rentIncreaseToCauseHardshipDetails("Financial hardship")
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder()
                .noticeOfRentIncrease(noticeOfRentIncrease)
                .build())
            .documents(List.of(rentNoticeDoc, invalidNoticeDoc, hardshipDoc))
            .build();

        NoticeOfRentIncreaseDto result = ApplicationMapper.mapNoticeOfRentIncreaseDetails(ptCaseEntity);

        assertThat(result.getReceivedLandlordNoticeProposingNewRent()).isEqualTo(YesOrNo.YES);
        assertThat(result.getNoUploadOfNoticeProposingNewRentReason()).isEqualTo("Paper copy only");
        assertThat(result.getNoticeLegallyValid()).isEqualTo(YesOrNo.NO);
        assertThat(result.getNoticeNotLegallyValidDetails()).isEqualTo("Incorrect notice period");
        assertThat(result.getRentIncreaseToCauseHardship()).isEqualTo(YesOrNo.YES);
        assertThat(result.getRentIncreaseToCauseHardshipDetails()).isEqualTo("Financial hardship");

        assertThat(result.getLandlordNoticeProposingNewRentDocument()).isEqualTo(
            TestFixture.newDocumentDto("rent_notice"));
        assertThat(result.getNoticeNotLegallyValidDocuments()).containsExactly(
            TestFixture.newDocumentDto("invalid_notice"));
        assertThat(result.getRentIncreaseHardshipDocuments()).containsExactly(
            TestFixture.newDocumentDto("hardship"));
    }

    @Test
    void shouldMapNoticeOfRentIncreaseDetailsWhenNoNoticeOfRentIncrease() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .build();

        NoticeOfRentIncreaseDto result = ApplicationMapper.mapNoticeOfRentIncreaseDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getReceivedLandlordNoticeProposingNewRent()).isNull();
        assertThat(result.getNoUploadOfNoticeProposingNewRentReason()).isNull();
        assertThat(result.getNoticeLegallyValid()).isNull();
        assertThat(result.getNoticeNotLegallyValidDetails()).isNull();
        assertThat(result.getRentIncreaseToCauseHardship()).isNull();
        assertThat(result.getRentIncreaseToCauseHardshipDetails()).isNull();
        assertThat(result.getLandlordNoticeProposingNewRentDocument()).isNull();
        assertThat(result.getNoticeNotLegallyValidDocuments()).isEmpty();
        assertThat(result.getRentIncreaseHardshipDocuments()).isEmpty();
    }

    @Test
    void shouldMapNoticeOfRentIncreaseDetailsWhenNoDocuments() {
        NoticeOfRentIncreaseEntity noticeOfRentIncrease = NoticeOfRentIncreaseEntity.builder()
            .receivedLandlordNoticeProposingNewRent(YesOrNo.YES)
            .noticeLegallyValid(YesOrNo.YES)
            .rentIncreaseToCauseHardship(YesOrNo.NO)
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder()
                .noticeOfRentIncrease(noticeOfRentIncrease)
                .build())
            .documents(Collections.emptyList())
            .build();

        NoticeOfRentIncreaseDto result = ApplicationMapper.mapNoticeOfRentIncreaseDetails(ptCaseEntity);

        assertThat(result.getReceivedLandlordNoticeProposingNewRent()).isEqualTo(YesOrNo.YES);
        assertThat(result.getNoticeLegallyValid()).isEqualTo(YesOrNo.YES);
        assertThat(result.getRentIncreaseToCauseHardship()).isEqualTo(YesOrNo.NO);
        assertThat(result.getRentIncreaseToCauseHardshipDetails()).isNull();
        assertThat(result.getLandlordNoticeProposingNewRentDocument()).isNull();
        assertThat(result.getNoticeNotLegallyValidDocuments()).isEmpty();
        assertThat(result.getRentIncreaseHardshipDocuments()).isEmpty();
    }

    @Test
    void shouldMapPropertyDetails() {
        DocumentEntity floorPlanDoc = TestFixture.newDocumentEntity("floor", DocumentType.PROPERTY_FLOOR_PLAN);
        DocumentEntity outsidePropertyDoc = TestFixture.newDocumentEntity("outside", DocumentType.OUTSIDE_PROPERTY);
        DocumentEntity roomDoc1 = TestFixture.newDocumentEntity("room1", DocumentType.PROPERTY_ROOMS);
        DocumentEntity roomDoc2 = TestFixture.newDocumentEntity("room2", DocumentType.PROPERTY_ROOMS);
        DocumentEntity repairsDoc = TestFixture.newDocumentEntity("repairs", DocumentType.TENANT_REPAIRS_EVIDENCE);

        TenancyDetailsEntity tenancyDetails = TenancyDetailsEntity.builder()
            .tenancyIncludeFacilities(YesOrNo.YES)
            .otherFacilitiesDetails("Parking and garden")
            .furnitureProvidedInTenancy(YesOrNo.YES)
            .furnitureProvidedInTenancyDetails("Bed, table")
            .additionalServicesProvidedInTenancy(YesOrNo.NO)
            .additionalServicesProvidedInTenancyDetails("None")
            .landlordRepairsDetails("Roof leak")
            .tenantRepairsDetails("Painted wall")
            .anyTenantsMadePropertyRepairs(YesNoNotSure.YES)
            .tenantsPropertyRepairsDetails("Repaired a window")
            .build();

        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .typeOfPropertyRenting(PropertyType.TERRACED_HOUSE)
            .rentingFlatDetails("Flat details")
            .rentingRoomDetails("Room details")
            .otherMethodOfRentDetails("Other details")
            .propertyFloorPlanAvailable(YesOrNo.YES)
            .floorplanManualDetails("Manual plan details")
            .propertyIndoorFeatures("Indoor features")
            .sharePropertyWithLandlord(YesOrNo.NO)
            .sharePropertyWithLandlordDetails("No sharing")
            .build();

        CasePropertyAddressEntity address = CasePropertyAddressEntity.builder()
            .addressLine1("123 Test Street")
            .addressLine2("Apt 4")
            .townCity("Manchester")
            .county("Greater Manchester")
            .postcode("M1 1AA")
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .propertyAddress(address)
            .casePropertyDetails(withTenancyDetails(casePropertyDetails, tenancyDetails))
            .documents(List.of(floorPlanDoc, outsidePropertyDoc, roomDoc1, roomDoc2, repairsDoc))
            .build();

        PropertyDetailsDto result = ApplicationMapper.mapPropertyDetails(ptCaseEntity);

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(expectedPropertyDetailsDto());
    }

    @Test
    void shouldMapPropertyDetailsWhenTenancyDetailsIsNull() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .propertyAddress(CasePropertyAddressEntity.builder().build())
            .casePropertyDetails(CasePropertyDetailsEntity.builder().build())
            .build();
        PropertyDetailsDto result = ApplicationMapper.mapPropertyDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getOtherFacilitiesAvailable()).isNull();
        assertThat(result.getLandlordRepairsDetails()).isNull();
        assertThat(result.getTenantsPropertyRepairsDetails()).isNull();
    }

    @Test
    void shouldMapPropertyDetailsWhenCasePropertyDetailsIsNull() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .propertyAddress(CasePropertyAddressEntity.builder().build())
            .casePropertyDetails(CasePropertyDetailsEntity.builder()
                .tenancyDetails(TenancyDetailsEntity.builder().build())
                .build())
            .build();
        PropertyDetailsDto result = ApplicationMapper.mapPropertyDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getPropertyType()).isNull();
        assertThat(result.getSharePropertyWithLandlord()).isNull();
    }

    @Test
    void shouldMapPropertyDetailsWhenAddressIsNull() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder()
                .tenancyDetails(TenancyDetailsEntity.builder().build())
                .build())
            .build();
        PropertyDetailsDto result = ApplicationMapper.mapPropertyDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getAddressLine1()).isNull();
        assertThat(result.getPostcode()).isNull();
    }

    @Test
    void shouldReturnNullWhenNoPropertyEntitiesAndNoDocumentsExist() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .documents(Collections.emptyList())
            .build();
        PropertyDetailsDto result = ApplicationMapper.mapPropertyDetails(ptCaseEntity);

        assertThat(result).isNull();
    }

    @Test
    void shouldMapPropertyDocumentsWhenNoOtherPropertyEntitiesExist() {
        DocumentEntity floorPlan = TestFixture.newDocumentEntity("floor-plan", DocumentType.PROPERTY_FLOOR_PLAN);

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .documents(List.of(floorPlan))
            .build();
        PropertyDetailsDto result = ApplicationMapper.mapPropertyDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getFloorPlanDocuments()).hasSize(1);
        assertThat(result.getFloorPlanDocuments().getFirst().getUrl())
            .isEqualTo(TestFixture.docStoreUrlFor("floor-plan"));
        assertThat(result.getFloorPlanDocuments().getFirst().getFilename()).isEqualTo("floor-plan.pdf");
        assertThat(result.getAddressLine1()).isNull();
        assertThat(result.getPropertyType()).isNull();
    }

    @Test
    void shouldMapRentDetails() {
        LocalDateTime startDate = LocalDateTime.of(2025, 1, 1, 0, 0);
        LocalDateTime endDate = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime originalStartDate = LocalDateTime.of(2024, 1, 1, 0, 0);

        TenancyDetailsEntity tenancyDetails = TenancyDetailsEntity.builder()
            .tribunalPreviouslyDeterminedTenancyRent(YesOrNo.YES)
            .previousTribunalCaseReference("TRIB-123")
            .currentTenancyStartDate(startDate)
            .tenancyEndDate(endDate)
            .currentTenancyReplaceOriginalTenancy(YesNoNotSure.YES)
            .originalTenancyStartDate(originalStartDate)
            .build();

        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .rentPaymentFrequency(Frequency.MONTHLY)
            .rentCostWeekly(new BigDecimal("100.00"))
            .rentCostFortnightly(new BigDecimal("200.00"))
            .rentCostMonthly(new BigDecimal("400.00"))
            .rentCostYearly(new BigDecimal("4800.00"))
            .rentIncludesCouncilTax(YesOrNo.YES)
            .councilTaxFrequency(Frequency.MONTHLY)
            .councilTaxCostWeekly(new BigDecimal("25.00"))
            .councilTaxCostFortnightly(new BigDecimal("50.00"))
            .councilTaxCostMonthly(new BigDecimal("100.00"))
            .councilTaxCostYearly(new BigDecimal("1200.00"))
            .councilTaxFrequencyAndCostDetails("Council tax details")
            .utilitiesPaidFrequency(Frequency.MONTHLY)
            .utilitiesCostWeekly(new BigDecimal("15.00"))
            .utilitiesCostFortnightly(new BigDecimal("30.00"))
            .utilitiesCostMonthly(new BigDecimal("60.00"))
            .utilitiesCostYearly(new BigDecimal("720.00"))
            .utilitiesFrequencyAndCostDetails("Utilities details")
            .rentInclusiveOfUtilityCharges(YesOrNo.YES)
            .additionalRentalServiceChargesVary(YesOrNo.YES)
            .varyingAdditionalRentalServiceChargesDetails("Service charge details")
            .otherHouseholdManagementCharges(YesOrNo.YES)
            .otherHouseholdManagementChargesDetails("Household management details")
            .applicantSuggestedMarketRent(new BigDecimal("1500.00"))
            .applicantSuggestedMarketRentReasons("Similar properties in the area rent for this amount")
            .additionalPropertyInfoToConsiderWhenDeterminingRent(YesOrNo.YES)
            .additionalPropertyInfoToConsiderWhenDeterminingRentDetails("Renovations")
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(withTenancyDetails(casePropertyDetails, tenancyDetails))
            .documents(List.of(
                TestFixture.newDocumentEntity("proposed_rent", DocumentType.TENANT_PROPOSED_MARKET_RENT_EVIDENCE)
                )
            )
            .build();

        RentDetailsDto result = ApplicationMapper.mapRentDetails(ptCaseEntity);

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(expectedRentDetailsDto(startDate, endDate, originalStartDate));
    }

    @Test
    void shouldMapRentDetailsWhenTenancyDetailsIsNull() {
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .rentPaymentFrequency(Frequency.MONTHLY)
            .rentCostMonthly(new BigDecimal("400.00"))
            .applicantSuggestedMarketRent(new BigDecimal("1500.00"))
            .build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(casePropertyDetails)
            .build();

        RentDetailsDto result = ApplicationMapper.mapRentDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getRentPaymentFrequency()).isEqualTo(Frequency.MONTHLY);
        assertThat(result.getRentCostMonthly()).isEqualTo(new BigDecimal("400.00"));
        assertThat(result.getApplicantSuggestedMarketRent()).isEqualTo(new BigDecimal("1500.00"));
        assertThat(result.getTribunalPreviouslyDeterminedTenancyRent()).isNull();
        assertThat(result.getCurrentTenancyStartDate()).isNull();
    }

    @Test
    void shouldMapRentDetailsWhenOnlyTenancyDetailsPopulated() {
        LocalDateTime startDate = LocalDateTime.of(2025, 1, 1, 0, 0);
        TenancyDetailsEntity tenancyDetails = TenancyDetailsEntity.builder()
            .tribunalPreviouslyDeterminedTenancyRent(YesOrNo.YES)
            .currentTenancyStartDate(startDate)
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder().tenancyDetails(tenancyDetails).build())
            .build();

        RentDetailsDto result = ApplicationMapper.mapRentDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getTribunalPreviouslyDeterminedTenancyRent()).isEqualTo(YesOrNo.YES);
        assertThat(result.getCurrentTenancyStartDate()).isEqualTo(startDate);
        assertThat(result.getRentPaymentFrequency()).isNull();
        assertThat(result.getRentCostMonthly()).isNull();
        assertThat(result.getApplicantSuggestedMarketRent()).isNull();
        assertThat(result.getSuggestedMarketRentEvidence()).isEmpty();
    }

    @Test
    void shouldMapDetailsWithoutEvidenceDocument() {
        CasePropertyDetailsEntity casePropertyDetails = CasePropertyDetailsEntity.builder()
            .applicantSuggestedMarketRent(new BigDecimal("1500.00"))
            .applicantSuggestedMarketRentFrequency(Frequency.OTHER)
            .applicantSuggestedMarketRentFrequencyOther("Every 4 weeks")
            .applicantSuggestedMarketRentReasons("Reasons")
            .additionalPropertyInfoToConsiderWhenDeterminingRent(YesOrNo.NO)
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(casePropertyDetails)
            .documents(Collections.emptyList())
            .build();

        RentDetailsDto result = ApplicationMapper.mapRentDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getApplicantSuggestedMarketRent()).isEqualTo(new BigDecimal("1500.00"));
        assertThat(result.getApplicantSuggestedMarketRentFrequency()).isEqualTo(Frequency.OTHER);
        assertThat(result.getApplicantSuggestedMarketRentFrequencyOther()).isEqualTo("Every 4 weeks");
        assertThat(result.getApplicantSuggestedMarketRentReasons()).isEqualTo("Reasons");
        assertThat(result.getAdditionalPropertyInfoToConsiderWhenDetermining()).isEqualTo(YesOrNo.NO);
        assertThat(result.getAdditionalPropertyInfoToConsiderWhenDeterminingDetails()).isNull();
        assertThat(result.getSuggestedMarketRentEvidence()).isEmpty();
    }

    @Test
    void shouldReturnNullWhenNoRentDetailsEntitiesExist() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .build();

        RentDetailsDto result = ApplicationMapper.mapRentDetails(ptCaseEntity);

        assertThat(result).isNull();
    }

    @Test
    void shouldMapMarketRentEvidenceDocumentWhenNoCasePropertyDetailsExists() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .documents(List.of(
                TestFixture.newDocumentEntity("proposed-rent", DocumentType.TENANT_PROPOSED_MARKET_RENT_EVIDENCE)
                )
            )
            .build();

        RentDetailsDto result = ApplicationMapper.mapRentDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getApplicantSuggestedMarketRent()).isNull();
        assertThat(result.getRentPaymentFrequency()).isNull();
        assertThat(result.getCurrentTenancyStartDate()).isNull();
        assertThat(result.getSuggestedMarketRentEvidence()).hasSize(1);
        DocumentDto evidence = result.getSuggestedMarketRentEvidence().getFirst();
        assertThat(evidence.getUrl()).isEqualTo(TestFixture.docStoreUrlFor("proposed-rent"));
        assertThat(evidence.getBinaryUrl())
            .isEqualTo(TestFixture.binaryStoreUrlFor("proposed-rent"));
        assertThat(evidence.getFilename()).isEqualTo("proposed-rent.pdf");
        assertThat(evidence.getContentType()).isEqualTo(MediaType.APPLICATION_PDF_VALUE);
        assertThat(evidence.getSize()).isEqualTo(2048L);
    }

    @Test
    void shouldMapLandlordResponse() {
        RespondentPropertyDetailsEntity respondentPropertyDetails = RespondentPropertyDetailsEntity.builder()
            .respondToTenantAnswersAboutTenancyDetails(YesOrNo.YES)
            .respondToTenantAnswersAboutTenancyDetailsDescription("Tenancy started in March, not January")
            .respondToTenantAnswersAboutPropertyDetails(YesOrNo.YES)
            .respondToTenantAnswersAboutPropertyDetailsDescription("The property has two bedrooms, not three")
            .agreeWithRentProposedByTenant(YesOrNo.NO)
            .landlordProposedRentAmountAndReasons("950 a month, in line with similar flats nearby")
            .landlordAddressCorrect(YesOrNo.NO)
            .agreeToDecisionWithoutHearing(YesOrNo.NO)
            .noDecisionWithoutHearingReason("The tenant's account is disputed")
            .agreeToDecisionWithoutInspection(YesOrNo.NO)
            .noDecisionWithoutInspectionReason("Condition in pictures not accurate")
            .build();

        CasePartyEntity landlord = CasePartyEntity.builder()
            .casePartyRole(PartyRole.LANDLORD)
            .phoneNumberForCalls("01234567890")
            .extraSupportRequired(YesOrNo.YES)
            .extraSupportRequiredDetails("Documents in large print")
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .parties(List.of(landlord))
            .casePropertyDetails(CasePropertyDetailsEntity.builder()
                                .respondentPropertyDetails(respondentPropertyDetails)
                                .build())
            .build();

        LandlordResponseDto result = ApplicationMapper.mapLandlordResponse(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getRespondToTenantAnswersAboutTenancyDetails()).isEqualTo(YesOrNo.YES);
        assertThat(result.getRespondToTenantAnswersAboutTenancyDetailsDescription())
            .isEqualTo("Tenancy started in March, not January");
        assertThat(result.getRespondToTenantAnswersAboutPropertyDetails()).isEqualTo(YesOrNo.YES);
        assertThat(result.getRespondToTenantAnswersAboutPropertyDetailsDescription())
            .isEqualTo("The property has two bedrooms, not three");
        assertThat(result.getAgreeWithRentProposedByTenant()).isEqualTo(YesOrNo.NO);
        assertThat(result.getLandlordProposedRentAmountAndReasons())
            .isEqualTo("950 a month, in line with similar flats nearby");
        assertThat(result.getDecisionWithoutHearing()).isEqualTo(YesOrNo.NO);
        assertThat(result.getDecisionWithoutHearingReason())
            .isEqualTo("The tenant's account is disputed");
        assertThat(result.getLandlordAddressCorrect()).isEqualTo(YesOrNo.NO);
        assertThat(result.getAgreeToDecisionWithoutInspection()).isEqualTo(YesOrNo.NO);
        assertThat(result.getNoDecisionWithoutInspectionReason())
            .isEqualTo("Condition in pictures not accurate");
        assertThat(result.getLandlordPhoneNumber()).isEqualTo("01234567890");
        assertThat(result.getExtraSupportRequired()).isEqualTo(YesOrNo.YES);
        assertThat(result.getExtraSupportRequiredDetails()).isEqualTo("Documents in large print");
        assertThat(result.getTenancyDetailsResponseEvidence()).isEmpty();
        assertThat(result.getPropertyDetailsResponseEvidence()).isEmpty();
    }

    @Test
    void shouldMapLandlordResponseEvidenceWhenRespondentPropertyDetailsAbsent() {
        DocumentEntity evidence = TestFixture.newDocumentEntity(
            "tenancy-evidence",
                     DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS);

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder().build())
            .documents(List.of(evidence))
            .build();

        LandlordResponseDto result = ApplicationMapper.mapLandlordResponse(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getRespondToTenantAnswersAboutTenancyDetails()).isNull();
        assertThat(result.getRespondToTenantAnswersAboutTenancyDetailsDescription()).isNull();
        assertThat(result.getRespondToTenantAnswersAboutPropertyDetails()).isNull();
        assertThat(result.getRespondToTenantAnswersAboutPropertyDetailsDescription()).isNull();
        assertThat(result.getLandlordAddressCorrect()).isNull();
        assertThat(result.getLandlordPhoneNumber()).isNull();
        assertThat(result.getAgreeToDecisionWithoutInspection()).isNull();
        assertThat(result.getNoDecisionWithoutInspectionReason()).isNull();
        assertThat(result.getTenancyDetailsResponseEvidence()).hasSize(1);
        DocumentDto evidenceDto = result.getTenancyDetailsResponseEvidence().getFirst();
        assertThat(evidenceDto.getUrl()).isEqualTo(TestFixture.docStoreUrlFor("tenancy-evidence"));
        assertThat(evidenceDto.getBinaryUrl()).isEqualTo(TestFixture.binaryStoreUrlFor("tenancy-evidence"));
        assertThat(evidenceDto.getFilename()).isEqualTo("tenancy-evidence.pdf");
        assertThat(evidenceDto.getContentType()).isEqualTo(MediaType.APPLICATION_PDF_VALUE);
        assertThat(evidenceDto.getSize()).isEqualTo(2048L);
        assertThat(result.getPropertyDetailsResponseEvidence()).isEmpty();
        assertThat(result.getProposedRentResponseEvidence()).isEmpty();
    }

    @Test
    void shouldMapLandlordPropertyDetailsEvidenceWhenRespondentPropertyDetailsAbsent() {
        DocumentEntity evidence = TestFixture.newDocumentEntity(
            "property-evidence",
                     DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_PROPERTY_DETAILS);
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder().build())
            .documents(List.of(evidence))
            .build();

        LandlordResponseDto result = ApplicationMapper.mapLandlordResponse(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getRespondToTenantAnswersAboutPropertyDetails()).isNull();
        assertThat(result.getLandlordPhoneNumber()).isNull();
        assertThat(result.getTenancyDetailsResponseEvidence()).isEmpty();
        assertThat(result.getPropertyDetailsResponseEvidence()).hasSize(1);
        assertThat(result.getAgreeToDecisionWithoutInspection()).isNull();
        assertThat(result.getNoDecisionWithoutInspectionReason()).isNull();
        assertThat(result.getProposedRentResponseEvidence()).isEmpty();
        DocumentDto evidenceDto = result.getPropertyDetailsResponseEvidence().getFirst();
        assertThat(evidenceDto.getUrl()).isEqualTo(TestFixture.docStoreUrlFor("property-evidence"));
        assertThat(evidenceDto.getBinaryUrl()).isEqualTo(TestFixture.binaryStoreUrlFor("property-evidence"));
        assertThat(evidenceDto.getFilename()).isEqualTo("property-evidence.pdf");
        assertThat(evidenceDto.getContentType()).isEqualTo(MediaType.APPLICATION_PDF_VALUE);
        assertThat(evidenceDto.getSize()).isEqualTo(2048L);
    }

    @Test
    void shouldMapLandlordProposedRentEvidenceWhenRespondentPropertyDetailsAbsent() {
        DocumentEntity evidence = DocumentEntity.builder()
            .documentType(DocumentType.EVIDENCE_SUPPORTING_RESPONDENT_PROPOSED_RENT_AND_REASONS)
            .url("http://dm-store/doc/proposed-rent-evidence")
            .binaryUrl("http://dm-store/doc/proposed-rent-evidence/binary")
            .fileName("proposed-rent-evidence.pdf")
            .contentType(MediaType.APPLICATION_PDF_VALUE)
            .size(1024L)
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder().build())
            .documents(List.of(evidence))
            .build();

        LandlordResponseDto result = ApplicationMapper.mapLandlordResponse(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getLandlordPhoneNumber()).isNull();
        assertThat(result.getTenancyDetailsResponseEvidence()).isEmpty();
        assertThat(result.getPropertyDetailsResponseEvidence()).isEmpty();
        assertThat(result.getProposedRentResponseEvidence()).hasSize(1);
        DocumentDto evidenceDto = result.getProposedRentResponseEvidence().getFirst();
        assertThat(evidenceDto.getUrl()).isEqualTo("http://dm-store/doc/proposed-rent-evidence");
        assertThat(evidenceDto.getBinaryUrl()).isEqualTo("http://dm-store/doc/proposed-rent-evidence/binary");
        assertThat(evidenceDto.getFilename()).isEqualTo("proposed-rent-evidence.pdf");
        assertThat(evidenceDto.getContentType()).isEqualTo(MediaType.APPLICATION_PDF_VALUE);
        assertThat(evidenceDto.getSize()).isEqualTo(1024L);
    }

    @Test
    void shouldNotMapTenantProposedRentEvidenceAsLandlordEvidence() {
        // The tenant's own proposed-rent evidence must never show up on the landlord's page
        DocumentEntity tenantEvidence = DocumentEntity.builder()
            .documentType(DocumentType.TENANT_PROPOSED_MARKET_RENT_EVIDENCE)
            .url("http://dm-store/doc/tenant-rent-evidence")
            .binaryUrl("http://dm-store/doc/tenant-rent-evidence/binary")
            .fileName("tenant-rent-evidence.pdf")
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder().build())
            .documents(List.of(tenantEvidence))
            .build();

        assertThat(ApplicationMapper.mapLandlordResponse(ptCaseEntity)).isNull();
    }

    @Test
    void shouldMapLandlordPhoneNumberWhenRespondentPropertyDetailsAbsent() {
        CasePartyEntity landlord = CasePartyEntity.builder()
            .casePartyRole(PartyRole.LANDLORD)
            .phoneNumberForCalls("01234567890")
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .parties(List.of(landlord))
            .casePropertyDetails(CasePropertyDetailsEntity.builder().build())
            .build();

        LandlordResponseDto result = ApplicationMapper.mapLandlordResponse(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getLandlordPhoneNumber()).isEqualTo("01234567890");
        assertThat(result.getRespondToTenantAnswersAboutTenancyDetails()).isNull();
        assertThat(result.getTenancyDetailsResponseEvidence()).isEmpty();
        assertThat(result.getProposedRentResponseEvidence()).isEmpty();
    }

    @Test
    void shouldReturnNullLandlordResponseWhenNothingExists() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .parties(Collections.emptyList())
            .casePropertyDetails(CasePropertyDetailsEntity.builder().build())
            .build();

        assertThat(ApplicationMapper.mapLandlordResponse(ptCaseEntity)).isNull();
    }

    @Test
    void shouldMapLandlordResponseWhenLandlordPartyAbsent() {
        RespondentPropertyDetailsEntity respondentPropertyDetails = RespondentPropertyDetailsEntity.builder()
            .respondToTenantAnswersAboutTenancyDetails(YesOrNo.YES)
            .respondToTenantAnswersAboutTenancyDetailsDescription("Tenancy started in March, not January")
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .parties(Collections.emptyList())
            .casePropertyDetails(CasePropertyDetailsEntity.builder()
                                .respondentPropertyDetails(respondentPropertyDetails)
                                .build())
            .build();

        LandlordResponseDto result = ApplicationMapper.mapLandlordResponse(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getRespondToTenantAnswersAboutTenancyDetails()).isEqualTo(YesOrNo.YES);
        assertThat(result.getLandlordPhoneNumber()).isNull();
    }

    @Test
    void shouldMapTenancyAgreement() {
        DocumentEntity document = TestFixture.newDocumentEntity("tenancy-agreement", DocumentType.TENANCY_AGREEMENT);

        TenancyDetailsEntity tenancyDetails = TenancyDetailsEntity.builder()
            .copyOfTenancyAgreement(YesOrNo.YES)
            .noTenancyAgreementReason("Reason")
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder().tenancyDetails(tenancyDetails).build())
            .documents(List.of(document))
            .build();

        TenancyAgreementDto result = ApplicationMapper.mapTenancyAgreement(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getCopyOfTenancyAgreement()).isEqualTo(YesOrNo.YES);
        assertThat(result.getNoTenancyAgreementReason()).isEqualTo("Reason");
        assertThat(result.getTenancyAgreementDocument()).isNotNull();
        assertThat(result.getTenancyAgreementDocument().getUrl())
            .isEqualTo(TestFixture.docStoreUrlFor("tenancy-agreement"));
        assertThat(result.getTenancyAgreementDocument().getBinaryUrl())
            .isEqualTo(TestFixture.binaryStoreUrlFor("tenancy-agreement"));
        assertThat(result.getTenancyAgreementDocument().getFilename()).isEqualTo("tenancy-agreement.pdf");
        assertThat(result.getTenancyAgreementDocument().getContentType()).isEqualTo(MediaType.APPLICATION_PDF_VALUE);
        assertThat(result.getTenancyAgreementDocument().getSize()).isEqualTo(2048L);
    }

    @Test
    void shouldMapNoticeDocumentsWhenNoNoticeOfRentIncreaseExists() {
        DocumentEntity notice = TestFixture.newDocumentEntity("notice", DocumentType.NEW_RENT_INCREASE_NOTICE);
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .documents(List.of(notice))
            .build();

        NoticeOfRentIncreaseDto result = ApplicationMapper.mapNoticeOfRentIncreaseDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getLandlordNoticeProposingNewRentDocument()).isNotNull();
        assertThat(result.getLandlordNoticeProposingNewRentDocument().getUrl())
            .isEqualTo(TestFixture.docStoreUrlFor("notice"));
        assertThat(result.getReceivedLandlordNoticeProposingNewRent()).isNull();
    }

    @Test
    void shouldMapTenancyAgreementWithoutEvidenceDocument() {
        TenancyDetailsEntity tenancyDetails = TenancyDetailsEntity.builder()
            .copyOfTenancyAgreement(YesOrNo.NO)
            .noTenancyAgreementReason("No agreement available")
            .build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .casePropertyDetails(CasePropertyDetailsEntity.builder().tenancyDetails(tenancyDetails).build())
            .documents(Collections.emptyList())
            .build();

        TenancyAgreementDto result = ApplicationMapper.mapTenancyAgreement(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getCopyOfTenancyAgreement()).isEqualTo(YesOrNo.NO);
        assertThat(result.getNoTenancyAgreementReason()).isEqualTo("No agreement available");
        assertThat(result.getTenancyAgreementDocument()).isNull();
    }

    @Test
    void shouldReturnNullWhenTenancyDetailsIsNullForTenancyAgreement() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .documents(Collections.emptyList())
            .build();

        TenancyAgreementDto result = ApplicationMapper.mapTenancyAgreement(ptCaseEntity);

        assertThat(result).isNull();
    }

    @Test
    public void shouldMapTenancyAgreementDocumentsWhenNoTenancyDetailsExists() {
        DocumentEntity document = TestFixture.newDocumentEntity("tenancy-agreement", DocumentType.TENANCY_AGREEMENT);

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .documents(List.of(document))
            .build();

        TenancyAgreementDto result = ApplicationMapper.mapTenancyAgreement(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getCopyOfTenancyAgreement()).isNull();
        assertThat(result.getNoTenancyAgreementReason()).isNull();
        assertThat(result.getTenancyAgreementDocument()).isNotNull();
        assertThat(result.getTenancyAgreementDocument().getUrl())
            .isEqualTo(TestFixture.docStoreUrlFor("tenancy-agreement"));
        assertThat(result.getTenancyAgreementDocument().getBinaryUrl())
            .isEqualTo(TestFixture.binaryStoreUrlFor("tenancy-agreement"));
        assertThat(result.getTenancyAgreementDocument().getFilename()).isEqualTo("tenancy-agreement.pdf");
        assertThat(result.getTenancyAgreementDocument().getContentType()).isEqualTo(MediaType.APPLICATION_PDF_VALUE);
        assertThat(result.getTenancyAgreementDocument().getSize()).isEqualTo(2048L);
    }

    @Test
    void shouldMapDocument() {
        DocumentEntity entity = TestFixture.newDocumentEntity("file", DocumentType.TENANCY_AGREEMENT);

        DocumentDto result = ApplicationMapper.mapDocument(entity);
        DocumentDto expectedDto = TestFixture.newDocumentDto("file");

        assertThat(result).isEqualTo(expectedDto);
    }

    @Test
    void shouldMapLandlordDetails() {
        CasePartyAddressEntity landlordAddress = CasePartyAddressEntity.builder()
            .addressLine1("1 Landlord Way")
            .addressLine2("Somewhere")
            .townCity("London")
            .county("Greater London")
            .postcode("SW1 1AA")
            .country("England")
            .build();

        RepresentativeTypeEntity landlordRepType = RepresentativeTypeEntity.builder()
            .typeName(RepresentativeType.LANDLORD_REPRESENTATIVE)
            .build();
        CasePartyRepresentativeEntity representative = CasePartyRepresentativeEntity.builder()
            .representativeType(landlordRepType)
            .firstName("Rep")
            .lastName("Jones")
            .organisationName("Rep Ltd")
            .emailAddress("rep@example.com")
            .phoneNumber("0987654321")
            .addressLine1("2 Rep Road")
            .addressLine2("Rep Area")
            .townCity("Leeds")
            .county("West Yorkshire")
            .postcode("LS1 1AA")
            .country("UK")
            .build();

        CasePartyEntity landlordParty = CasePartyEntity.builder()
            .firstName("Lord")
            .lastName("Landlord")
            .organisationName("Landlord Estates")
            .emailAddress("landlord@example.com")
            .phoneNumberForCalls("0123456789")
            .casePartyRole(PartyRole.LANDLORD)
            .address(landlordAddress)
            .hasRepresentative(YesNoNotSure.YES)
            .representatives(List.of(representative))
            .build();

        CasePartyEntity partyWithoutRole = CasePartyEntity.builder().firstName("NoRole").build();

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .caseReference(CASE_REFERENCE)
            .parties(List.of(partyWithoutRole, landlordParty))
            .build();

        LandlordDetailsDto result = ApplicationMapper.mapLandlordDetails(ptCaseEntity);

        assertThat(result).isNotNull();
        assertThat(result.getHasRepresentative()).isEqualTo(YesNoNotSure.YES);
        assertThat(result.getLandlord().getFirstName()).isEqualTo("Lord");
        assertThat(result.getLandlord().getAddressLine1()).isEqualTo("1 Landlord Way");
        assertThat(result.getLandlord().getCountry()).isEqualTo("England");
        assertThat(result.getRepresentative())
            .usingRecursiveComparison()
            .isEqualTo(PartyDto.builder()
                           .firstName("Rep")
                           .lastName("Jones")
                           .organisationName("Rep Ltd")
                           .emailAddress("rep@example.com")
                           .phoneNumber("0987654321")
                           .addressLine1("2 Rep Road")
                           .addressLine2("Rep Area")
                           .postTown("Leeds")
                           .county("West Yorkshire")
                           .postcode("LS1 1AA")
                           .country("UK")
                           .build());

        CasePartyEntity applicant = CasePartyEntity.builder().ptCase(ptCaseEntity).build();
        assertThat(ApplicationMapper.toEnrichedDto(applicant, AWAITING_SUBMISSION_TO_HMCTS).getLandlordDetails())
            .usingRecursiveComparison()
            .isEqualTo(result);
    }

    @Test
    void shouldMapLandlordDetailsWithoutRepresentative() {
        CasePartyEntity landlordParty = CasePartyEntity.builder()
            .firstName("Lord")
            .casePartyRole(PartyRole.LANDLORD)
            .hasRepresentative(YesNoNotSure.NO)
            .build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().parties(List.of(landlordParty)).build();

        LandlordDetailsDto result = ApplicationMapper.mapLandlordDetails(ptCaseEntity);

        assertThat(result.getLandlord().getFirstName()).isEqualTo("Lord");
        assertThat(result.getHasRepresentative()).isEqualTo(YesNoNotSure.NO);
        assertThat(result.getRepresentative()).isNull();
    }

    @Test
    void shouldMapLandlordDetailsWhenPartiesEmpty() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .caseReference(CASE_REFERENCE)
            .parties(Collections.emptyList())
            .build();

        assertThat(ApplicationMapper.mapLandlordDetails(ptCaseEntity)).isNull();
        CasePartyEntity applicant = CasePartyEntity.builder().ptCase(ptCaseEntity).build();
        assertThat(ApplicationMapper.toEnrichedDto(applicant, AWAITING_SUBMISSION_TO_HMCTS).getLandlordDetails())
            .isNull();
    }

    @Test
    void shouldMapPartyRepresentative() {
        CasePartyRepresentativeEntity entity = CasePartyRepresentativeEntity.builder()
            .firstName("Rep")
            .townCity("Leeds")
            .country("UK")
            .build();

        PartyDto result = ApplicationMapper.mapPartyRepresentative(entity);

        assertThat(result.getFirstName()).isEqualTo("Rep");
        assertThat(result.getPostTown()).isEqualTo("Leeds");
        assertThat(result.getCountry()).isEqualTo("UK");
        assertThat(result.getLastName()).isNull();
    }

    @Test
    void shouldGetRepresentativeWithType() {
        CasePartyRepresentativeEntity representative = CasePartyRepresentativeEntity.builder()
            .representativeType(RepresentativeTypeEntity.builder()
                                    .typeName(RepresentativeType.LANDLORD_REPRESENTATIVE).build())
            .build();
        CasePartyEntity party = CasePartyEntity.builder().representatives(List.of(representative)).build();

        assertThat(ApplicationMapper.getRepresentativeWithType(party, RepresentativeType.LANDLORD_REPRESENTATIVE))
            .isSameAs(representative);
        assertThat(ApplicationMapper.getRepresentativeWithType(
            CasePartyEntity.builder().build(), RepresentativeType.LANDLORD_REPRESENTATIVE)).isNull();
    }

    @Test
    void shouldMapPartyWhenEntityNull() {
        assertThat(ApplicationMapper.mapParty(null)).isNull();
    }

    @Test
    void shouldMapHelpWithFeesDetails() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .applicationFee(applicationFeeWithHelpWithFees())
            .build();

        HelpWithFeesDto result = ApplicationMapper.mapHelpWithFeesDetails(ptCaseEntity);

        assertThat(result.getNeedHelpWithFees()).isEqualTo(YesOrNo.YES);
        assertThat(result.getAppliedForHelpWithFees()).isEqualTo(YesOrNo.YES);
        assertThat(result.getReferenceNumber()).isEqualTo(HWF_REFERENCE);
    }

    @Test
    void shouldMapHelpWithFeesDetailsWhenNoApplicationFee() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();

        HelpWithFeesDto result = ApplicationMapper.mapHelpWithFeesDetails(ptCaseEntity);

        assertThat(result).isEqualTo(HelpWithFeesDto.builder().build());
    }

    @Test
    void shouldMapHelpWithFeesDetailsWhenApplicationFeeHasNoHelpWithFees() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .applicationFee(ApplicationFeeEntity.builder().build())
            .build();

        HelpWithFeesDto result = ApplicationMapper.mapHelpWithFeesDetails(ptCaseEntity);

        assertThat(result).isEqualTo(HelpWithFeesDto.builder().build());
    }

    private static CasePropertyAddressEntity propertyAddress(String postcode) {
        return CasePropertyAddressEntity.builder()
            .addressLine1("123 Test St")
            .townCity("London")
            .postcode(postcode)
            .build();
    }

    private static CasePartyAddressEntity partyAddress(String postcode) {
        return CasePartyAddressEntity.builder()
            .addressLine1("123 Test St")
            .townCity("London")
            .postcode(postcode)
            .build();
    }

    private static TenancyDetailsEntity tenancyDetails(TenancyType tenancyType) {
        return TenancyDetailsEntity.builder()
            .tenancyType(tenancyType)
            .copyOfTenancyAgreement(YesOrNo.YES)
            .noTenancyAgreementReason("No agreement reason")
            .build();
    }

    private static CasePropertyDetailsEntity withTenancyDetails(
        CasePropertyDetailsEntity casePropertyDetails,
        TenancyDetailsEntity tenancyDetails
    ) {
        casePropertyDetails.setTenancyDetails(tenancyDetails);
        return casePropertyDetails;
    }

    private static CasePropertyDetailsEntity casePropertyDetails() {
        return CasePropertyDetailsEntity.builder()
            .typeOfPropertyRenting(PropertyType.TERRACED_HOUSE)
            .applicantSuggestedMarketRent(new BigDecimal("1200.00"))
            .applicantSuggestedMarketRentReasons("Market rate for the area")
            .additionalPropertyInfoToConsiderWhenDeterminingRent(YesOrNo.YES)
            .additionalPropertyInfoToConsiderWhenDeterminingRentDetails("Renovations")
            .decisionWithoutHearing(YesOrNo.YES)
            .decisionWithoutHearingReason("Hearing reason")
            .agreeToDecisionWithoutInspection(YesOrNo.YES)
            .noDecisionWithoutInspectionReason("Inspection reason")
            .build();
    }

    private static PTCaseEntity ptCase(CasePropertyAddressEntity propertyAddress, TenancyDetailsEntity tenancyDetails) {
        return PTCaseEntity.builder()
            .caseReference(CASE_REFERENCE)
            .createdDate(CREATED_DATE)
            .propertyAddress(propertyAddress)
            .casePropertyDetails(withTenancyDetails(casePropertyDetails(), tenancyDetails))
            .documents(List.of(
                TestFixture.newDocumentEntity("tenancy", DocumentType.TENANCY_AGREEMENT)
            ))
            .build();
    }

    private static CasePartyEntity caseParty(
        PTCaseEntity ptCase,
        UUID idamId,
        YesOrNo textUpdates,
        CasePartyAddressEntity address
    ) {
        return CasePartyEntity.builder()
            .firstName(FIRST_NAME)
            .lastName(LAST_NAME)
            .organisationName(COMPANY_NAME)
            .referenceNumberForCommunications(REFERENCE_NUMBER)
            .emailAddress(EMAIL)
            .phoneNumberForCalls(PHONE_NUMBER)
            .textUpdatesPhoneNumber(MOBILE_NUMBER)
            .ptCase(ptCase)
            .idamId(idamId)
            .textUpdates(textUpdates)
            .extraSupportRequired(YesOrNo.YES)
            .extraSupportRequiredDetails("Hearing loop required")
            .address(address)
            .build();
    }

    private static CasePartyEntity fullCaseParty(UUID userId) {
        PTCaseEntity ptCase = ptCase(propertyAddress(POSTCODE), tenancyDetails(TENANCY_TYPE));
        ptCase.setCaseSubType(ApplicationType.CHALLENGE_RENT_INCREASE);
        ptCase.setApplicationFee(applicationFeeWithHelpWithFees());

        return caseParty(
            ptCase,
            userId,
            YesOrNo.YES,
            partyAddress(POSTCODE)
        );
    }

    private static EnrichedApplicationDto expectedDto(UUID userId) {
        return EnrichedApplicationDto.builder()
            .caseReference(CASE_REFERENCE)
            .state(AWAITING_SUBMISSION_TO_HMCTS)
            .postcode(POSTCODE)
            .applicationType(APPLICATION_TYPE)
            .tenancyType(TENANCY_TYPE)
            .applicantFirstName(FIRST_NAME)
            .applicantLastName(LAST_NAME)
            .email(EMAIL)
            .applicantIdamUserId(userId)
            .createdDate(CREATED_DATE)
            .applicantContactPreferences(
                ContactPreferencesDto.builder()
                    .phoneNumber(PHONE_NUMBER)
                    .textUpdatesPhoneNumber(MOBILE_NUMBER)
                    .contactByText(YesOrNo.YES)
                    .build())
            .tenantDetails(
                TenantDetailsDto.builder()
                    .firstName(FIRST_NAME)
                    .lastName(LAST_NAME)
                    .companyName(COMPANY_NAME)
                    .referenceNumberForCommunications(REFERENCE_NUMBER)
                    .build())
            .hearingInspectionDetails(
                HearingInspectionDetailsDto.builder()
                    .hearingRequested(YesOrNo.YES)
                    .reasonHearingRequested("Hearing reason")
                    .agreeToDecisionWithoutInspection(YesOrNo.YES)
                    .noDecisionWithoutInspectionReason("Inspection reason")
                    .build())
            .noticeOfRentIncreaseDetails(
                NoticeOfRentIncreaseDto.builder()
                    .noticeNotLegallyValidDocuments(List.of())
                    .rentIncreaseHardshipDocuments(List.of())
                    .build())
            .propertyDetails(
                PropertyDetailsDto.builder()
                    .addressLine1("123 Test St")
                    .postTown("London")
                    .postcode(POSTCODE)
                    .propertyType(PropertyType.TERRACED_HOUSE)
                    .floorPlanDocuments(List.of())
                    .propertyRoomsDocuments(List.of())
                    .outsidePropertyDocuments(List.of())
                    .repairsEvidenceDocuments(List.of())
                    .build())
            .rentDetails(
                RentDetailsDto.builder()
                    .applicantSuggestedMarketRent(new BigDecimal("1200.00"))
                    .applicantSuggestedMarketRentReasons("Market rate for the area")
                    .suggestedMarketRentEvidence(List.of())
                    .additionalPropertyInfoToConsiderWhenDetermining(YesOrNo.YES)
                    .additionalPropertyInfoToConsiderWhenDeterminingDetails("Renovations")
                    .build())
            .tenancyAgreementDetails(
                TenancyAgreementDto.builder()
                    .copyOfTenancyAgreement(YesOrNo.YES)
                    .noTenancyAgreementReason("No agreement reason")
                    .tenancyAgreementDocument(
                        TestFixture.newDocumentDto("tenancy")
                            )
                    .build())
            .extraSupportDetails(
                ExtraSupportDto.builder()
                    .extraSupportRequired(YesOrNo.YES)
                    .extraSupportRequiredDetails("Hearing loop required")
                    .build())
            .helpWithFeesDetails(
                HelpWithFeesDto.builder()
                    .needHelpWithFees(YesOrNo.YES)
                    .appliedForHelpWithFees(YesOrNo.YES)
                    .referenceNumber(HWF_REFERENCE)
                    .build())
            .build();
    }

    private static PropertyDetailsDto expectedPropertyDetailsDto() {
        return PropertyDetailsDto.builder()
            .addressLine1("123 Test Street")
            .addressLine2("Apt 4")
            .postTown("Manchester")
            .county("Greater Manchester")
            .postcode("M1 1AA")
            .propertyType(PropertyType.TERRACED_HOUSE)
            .rentingFlatDetails("Flat details")
            .rentingRoomDetails("Room details")
            .otherMethodRentingDetails("Other details")
            .propertyFloorPlanAvailable(YesOrNo.YES)
            .floorPlanManualDetails("Manual plan details")
            .floorPlanDocuments(
                List.of(
                    TestFixture.newDocumentDto("floor")
                )
            )
            .indoorFeatures("Indoor features")
            .otherFacilitiesAvailable(YesOrNo.YES)
            .otherFacilitiesDetails("Parking and garden")
            .outsidePropertyDocuments(List.of(TestFixture.newDocumentDto("outside")))
            .propertyRoomsDocuments(List.of(
                TestFixture.newDocumentDto("room1"),
                TestFixture.newDocumentDto("room2")))
            .furnitureProvidedInTenancy(YesOrNo.YES)
            .furnitureProvidedInTenancyDetails("Bed, table")
            .additionalServicesProvidedInTenancy(YesOrNo.NO)
            .additionalServicesProvidedInTenancyDetails("None")
            .sharePropertyWithLandlord(YesOrNo.NO)
            .sharePropertyWithLandlordDetails("No sharing")
            .landlordRepairsDetails("Roof leak")
            .tenantRepairsDetails("Painted wall")
            .anyTenantsMadePropertyRepairs(YesNoNotSure.YES)
            .tenantsPropertyRepairsDetails("Repaired a window")
            .repairsEvidenceDocuments(
                List.of(
                    TestFixture.newDocumentDto("repairs")
                )
            )
            .build();
    }

    private static RentDetailsDto expectedRentDetailsDto(
        LocalDateTime startDate,
        LocalDateTime endDate,
        LocalDateTime originalStartDate
    ) {
        return RentDetailsDto.builder()
            .tribunalPreviouslyDeterminedTenancyRent(YesOrNo.YES)
            .previousTribunalCaseReference("TRIB-123")
            .rentPaymentFrequency(Frequency.MONTHLY)
            .rentCostWeekly(new BigDecimal("100.00"))
            .rentCostFortnightly(new BigDecimal("200.00"))
            .rentCostMonthly(new BigDecimal("400.00"))
            .rentCostYearly(new BigDecimal("4800.00"))
            .rentIncludesCouncilTax(YesOrNo.YES)
            .councilTaxFrequency(Frequency.MONTHLY)
            .councilTaxCostWeekly(new BigDecimal("25.00"))
            .councilTaxCostFortnightly(new BigDecimal("50.00"))
            .councilTaxCostMonthly(new BigDecimal("100.00"))
            .councilTaxCostYearly(new BigDecimal("1200.00"))
            .councilTaxFrequencyAndCostDetails("Council tax details")
            .utilitiesPaidFrequency(Frequency.MONTHLY)
            .utilitiesCostWeekly(new BigDecimal("15.00"))
            .utilitiesCostFortnightly(new BigDecimal("30.00"))
            .utilitiesCostMonthly(new BigDecimal("60.00"))
            .utilitiesCostYearly(new BigDecimal("720.00"))
            .utilitiesPaidFrequencyAndCostDetails("Utilities details")
            .rentInclusiveOfUtilityCharges(YesOrNo.YES)
            .currentTenancyStartDate(startDate)
            .currentTenancyEndDate(endDate)
            .currentTenancyReplaceOriginalTenancy(YesNoNotSure.YES)
            .originalTenancyStartDate(originalStartDate)
            .additionalRentalServiceChargesVary(YesOrNo.YES)
            .varyingAdditionalRentalServiceChargesDetails("Service charge details")
            .anyOtherHouseholdManagementCharges(YesOrNo.YES)
            .otherHouseholdManagementChargesDetails("Household management details")
            .applicantSuggestedMarketRent(new BigDecimal("1500.00"))
            .applicantSuggestedMarketRentReasons("Similar properties in the area rent for this amount")
            .suggestedMarketRentEvidence(List.of(
                                         TestFixture.newDocumentDto("proposed_rent")
                )
            )
            .additionalPropertyInfoToConsiderWhenDetermining(YesOrNo.YES)
            .additionalPropertyInfoToConsiderWhenDeterminingDetails("Renovations")
            .build();
    }

    private static ApplicationFeeEntity applicationFeeWithHelpWithFees() {
        return ApplicationFeeEntity.builder()
            .helpWithFees(FeeHelpWithFeesEntity.builder()
                              .needHelpWithFees(YesOrNo.YES)
                              .appliedForHelpWithFees(YesOrNo.YES)
                              .referenceNumber(HWF_REFERENCE)
                              .build())
            .build();
    }
}
