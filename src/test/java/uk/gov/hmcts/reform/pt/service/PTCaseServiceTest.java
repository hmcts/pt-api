package uk.gov.hmcts.reform.pt.service;

import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.domain.ApplicantContactPreferences;
import uk.gov.hmcts.reform.pt.ccd.domain.ApplicationType;
import uk.gov.hmcts.reform.pt.ccd.domain.RentDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.ExtraSupportDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.HearingPropertyInspectionDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.DocumentType;
import uk.gov.hmcts.reform.pt.ccd.domain.HelpWithFeesDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordResponse;
import uk.gov.hmcts.reform.pt.ccd.domain.NoticeOfRentIncreaseDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyRole;
import uk.gov.hmcts.reform.pt.ccd.domain.PropertyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyAgreementDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.TenantDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.YesNoNotSure;
import uk.gov.hmcts.reform.pt.entity.ApplicationFeeEntity;
import uk.gov.hmcts.reform.pt.entity.CasePartyAccessEntity;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.DocumentEntity;
import uk.gov.hmcts.reform.pt.entity.FeeHelpWithFeesEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.entity.TenancyDetailsEntity;
import uk.gov.hmcts.reform.pt.exception.CaseNotFoundException;
import uk.gov.hmcts.reform.pt.repository.CasePartyRepository;
import uk.gov.hmcts.reform.pt.repository.PTCaseRepository;
import uk.gov.hmcts.reform.pt.repository.CasePartyAccessRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.pt.ccd.domain.TenancyType.ASSURED_PERIODIC_TENANCY;

@TestClassOrder(ClassOrderer.OrderAnnotation.class)
@ExtendWith(MockitoExtension.class)
class PTCaseServiceTest {

    private static final long CASE_REFERENCE = 1234567890123456L;

    @Mock
    private PTCaseRepository ptCaseRepository;

    @Mock
    private CasePartyService casePartyService;

    @Mock
    private TenancyDetailsService tenancyDetailsService;

    @Mock
    private CasePartyAccessRepository casePartyAccessRepository;

    @Mock
    private CasePartyRepository casePartyRepository;

    @Mock
    private NoticeOfRentIncreaseService noticeOfRentIncreaseService;

    @Mock
    private RespondentPropertyDetailsService respondentPropertyDetailsService;

    @Mock
    private DocumentService documentService;

    @Mock
    private CasePropertyDetailsService casePropertyDetailsService;

    @Mock
    private AddressService addressService;

    @Mock
    private DocumentUploadValidator documentUploadValidator;

    @Captor
    private ArgumentCaptor<PTCaseEntity> ptCaseEntityCaptor;

    @InjectMocks
    private PTCaseService ptCaseService;

    @Nested
    @Order(1)
    class PTCaseServiceTestDirectCrudOperations {
        @Test
        @DisplayName("Should save a case entity built from the case reference")
        void createCase() {
            ApplicationType applicationType = ApplicationType.CHALLENGE_RENT_INCREASE;

            when(casePartyService.createApplicantCaseParty(any(), any(), any()))
                .thenReturn(CasePartyEntity.builder().build());
            when(tenancyDetailsService.getTenancyDetailsOrCreateIfNotExists(
                     eq(ASSURED_PERIODIC_TENANCY),
                     any(PTCaseEntity.class)
                 )
            ).thenReturn(TenancyDetailsEntity.builder().build());

            PTCase ptCase = PTCase.builder()
                .applicantFirstName("John")
                .applicationType(applicationType)
                .tenancyType(ASSURED_PERIODIC_TENANCY)
                .build();
            UUID userId = UUID.randomUUID();
            long caseReference = 1234567890123456L;

            ptCaseService.createCase(caseReference, userId, ptCase);

            verify(ptCaseRepository).save(ptCaseEntityCaptor.capture());
            PTCaseEntity savedEntity = ptCaseEntityCaptor.getValue();

            assertThat(savedEntity.getCaseReference()).isEqualTo(caseReference);
            verify(casePartyService).createApplicantCaseParty(any(PTCaseEntity.class), eq(ptCase), eq(userId));
        }

        @Test
        @DisplayName("Should delete every document held for the case, from CDAM as well as the database")
        void deleteDocumentsForCaseDeletesEveryDocument() {
            long caseReference = 1234567890123456L;
            DocumentEntity first = DocumentEntity.builder().id(1L).build();
            DocumentEntity second = DocumentEntity.builder().id(2L).build();

            when(documentService.findAllForCase(caseReference)).thenReturn(List.of(first, second));

            ptCaseService.deleteDocumentsForCase(caseReference);

            verify(documentService).deleteDocument(1L, caseReference);
            verify(documentService).deleteDocument(2L, caseReference);
        }

        @Test
        @DisplayName("Should delete the case when the case exists")
        void deleteCaseDeletesCase() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();
            List<CasePartyAccessEntity> accessCodes = List.of(CasePartyAccessEntity.builder().build());

            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));
            when(casePartyAccessRepository.findAllByPtCaseCaseReference(caseReference)).thenReturn(accessCodes);

            ptCaseService.deleteCase(caseReference);

            verify(casePartyAccessRepository).deleteAll(accessCodes);
            verify(ptCaseRepository).delete(ptCaseEntity);
        }

        @Test
        @DisplayName("Should throw CaseNotFoundException when deleting a case that does not exist")
        void deleteCaseThrowsWhenCaseNotFound() {
            long caseReference = 1234567890123456L;

            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> ptCaseService.deleteCase(caseReference))
                .isInstanceOf(CaseNotFoundException.class);

            verify(ptCaseRepository, times(0)).delete(any());
        }

        @Test
        @DisplayName("Should update the case party and application when the case exists")
        void updateCaseUpdatesPartyAndApplication() {
            long caseReference = 1234567890123456L;
            ApplicationType applicationType = ApplicationType.CHALLENGE_RENT_INCREASE;

            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            CasePartyEntity caseParty = CasePartyEntity.builder()
                .id(1L)
                .ptCase(ptCaseEntity)
                .build();

            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.APPLICANT))
                .thenReturn(Optional.of(caseParty));
            CasePartyEntity landlord = CasePartyEntity.builder()
                .casePartyRole(PartyRole.LANDLORD)
                .build();
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.LANDLORD))
                .thenReturn(Optional.of(landlord));

            HearingPropertyInspectionDetails hearingInspectionDetails = HearingPropertyInspectionDetails.builder()
                .hearingRequested(YesOrNo.YES)
                .agreeToDecisionWithoutInspection(YesOrNo.NO)
                .noDecisionWithoutInspectionReason("Inspection needed")
                .build();

            NoticeOfRentIncreaseDetails noticeDetails = NoticeOfRentIncreaseDetails.builder()
                .receivedLandlordNoticeProposingNewRent(YesOrNo.YES)
                .noticeLegallyValid(YesOrNo.YES)
                .rentIncreaseToCauseHardship(YesOrNo.NO)
                .rentIncreaseToCauseHardshipDetails("Hardship expected")
                .build();

            PropertyDetails propertyDetails = PropertyDetails.builder()
                .addressLine1("123 Main St")
                .postcode("AB1 2CD")
                .build();

            RentDetails rentDetails = RentDetails.builder().build();
            LandlordResponse landlordResponse = LandlordResponse.builder()
                .respondToTenantAnswersAboutTenancyDetails(YesOrNo.YES)
                .landlordPhoneNumber("01234567890")
                .build();
            TenancyAgreementDetails tenancyAgreementDetails = TenancyAgreementDetails.builder().build();
            LandlordDetails landlordDetails = LandlordDetails.builder()
                .hasRepresentative(YesNoNotSure.YES)
                .build();
            ExtraSupportDetails extraSupportDetails = ExtraSupportDetails.builder()
                .extraSupportRequired(YesOrNo.YES)
                .extraSupportRequiredDetails("Help")
                .build();

            PTCase ptCase = PTCase.builder()
                .applicantFirstName("Jane")
                .applicantLastName("Doe")
                .email("jane@example.com")
                .postcode("AB1 2CD")
                .applicationType(applicationType)
                .applicantContactPreferences(ApplicantContactPreferences.builder()
                                                 .textUpdates(YesOrNo.YES)
                                                 .textUpdatesPhoneNumber("07777777777")
                                                 .phoneNumberForCalls("01111111111")
                                                 .build())
                .tenantDetails(TenantDetails.builder()
                                   .companyName("Test Company")
                                   .referenceNumberForCommunications("REF12")
                                   .build())
                .hearingInspectionDetails(hearingInspectionDetails)
                .noticeOfRentIncreaseDetails(noticeDetails)
                .propertyDetails(propertyDetails)
                .rentDetails(rentDetails)
                .tenancyAgreementDetails(tenancyAgreementDetails)
                .landlordDetails(landlordDetails)
                .extraSupportDetails(extraSupportDetails)
                .landlordResponse(landlordResponse)
                .build();

            ptCaseService.updateCase(caseReference, ptCase);

            assertThat(caseParty)
                .extracting(
                    CasePartyEntity::getFirstName,
                    CasePartyEntity::getLastName,
                    CasePartyEntity::getEmailAddress,
                    CasePartyEntity::getPhoneNumberForCalls,
                    CasePartyEntity::getTextUpdatesPhoneNumber,
                    CasePartyEntity::getOrganisationName,
                    CasePartyEntity::getReferenceNumberForCommunications,
                    CasePartyEntity::getExtraSupportRequired,
                    CasePartyEntity::getExtraSupportRequiredDetails
                )
                .containsExactly(
                    "Jane",
                    "Doe",
                    "jane@example.com",
                    "01111111111",
                    "07777777777",
                    "Test Company",
                    "REF12",
                    YesOrNo.YES,
                    "Help"
                );

            verify(casePartyRepository, times(4)).save(caseParty);
            verify(casePartyService).updateLandlordWithLandlordResponse(landlordResponse, landlord);
            verify(addressService).updatePropertyAddress(any(PartyDetails.class), eq(caseParty), eq(ptCaseEntity));
            assertThat(caseParty.getTextUpdates()).isEqualTo(YesOrNo.YES);
            verify(ptCaseRepository).save(ptCaseEntity);
            verify(casePropertyDetailsService).updateWithPropertyInspectionDetails(
                ptCaseEntity,
                hearingInspectionDetails
            );
            verify(noticeOfRentIncreaseService).updateNoticeOfRentIncreaseDetails(noticeDetails, ptCaseEntity);
            verify(documentService).updateDocumentsForNoticeOfRentIncrease(noticeDetails, ptCaseEntity);
            verify(tenancyDetailsService).updateWithPropertyDetails(ptCaseEntity, propertyDetails);
            verify(casePropertyDetailsService).updateWithPropertyDetails(ptCaseEntity, propertyDetails);
            verify(documentService).updateDocumentsForPropertyDetails(propertyDetails, ptCaseEntity);
            verify(tenancyDetailsService).updateWithRentDetails(ptCaseEntity, rentDetails);
            verify(casePropertyDetailsService).updateWithRentDetails(ptCaseEntity, rentDetails);
            verify(documentService).updateDocumentsForRentDetails(rentDetails, ptCaseEntity);
            verify(tenancyDetailsService).updateWithTenancyAgreementDetails(ptCaseEntity, tenancyAgreementDetails);
            verify(documentService).updateDocumentsForTenancyAgreementDetails(tenancyAgreementDetails, ptCaseEntity);
            verify(casePartyService).updateWithLandlordDetails(ptCaseEntity, landlordDetails);
            verify(respondentPropertyDetailsService).updateLandlordResponse(landlordResponse, ptCaseEntity);
        }

        @Test
        @DisplayName("Should throw CaseNotFoundException when case is not found for the case reference")
        void updateCaseThrowsWhenPTCaseNotFound() {
            long caseReference = 1234567890123456L;
            PTCase ptCase = PTCase.builder().build();

            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> ptCaseService.updateCase(caseReference, ptCase))
                .isInstanceOf(CaseNotFoundException.class);
        }

        @Test
        @DisplayName("Should throw CaseNotFoundException when no applicant case party is found for the case reference")
        void updateCaseThrowsWhenCasePartyNotFound() {
            long caseReference = 1234567890123456L;
            PTCase ptCase = PTCase.builder().build();
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();

            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));
            when(casePartyService.getPartyForCaseByRole(
                ptCaseEntity,
                PartyRole.APPLICANT
            )).thenReturn(Optional.empty());

            assertThatThrownBy(() -> ptCaseService.updateCase(caseReference, ptCase))
                .isInstanceOf(CaseNotFoundException.class);
        }
    }

    @Nested
    @Order(2)
    class PTCaseServiceTestAmendedPropertiesApplyChanges {
        @Test
        @DisplayName("Should update rent details when rentDetails is present")
        void updateRentDetailsSuccess() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            RentDetails rentDetails = RentDetails.builder().build();
            PTCase ptCase = PTCase.builder()
                .rentDetails(rentDetails)
                .build();

            ptCaseService.updateRentDetails(ptCase, ptCaseEntity);

            verify(tenancyDetailsService).updateWithRentDetails(ptCaseEntity, rentDetails);
            verify(casePropertyDetailsService).updateWithRentDetails(ptCaseEntity, rentDetails);
            verify(documentService).updateDocumentsForRentDetails(rentDetails, ptCaseEntity);
        }

        @Test
        @DisplayName("Should skip updating tenancy agreement details when tenancyAgreementDetails is null")
        void updateTenancyAgreementDetailsSkippedWhenNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .tenancyAgreementDetails(null)
                .build();

            ptCaseService.updateTenancyAgreementDetails(ptCase, ptCaseEntity);

            verify(tenancyDetailsService, never()).updateWithTenancyAgreementDetails(any(), any());
            verify(documentService, never()).updateDocumentsForTenancyAgreementDetails(any(), any());
        }

        @Test
        @DisplayName("Should skip updating landlord details when landlordDetails is null")
        void updateLandlordDetailsSkippedWhenNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .landlordDetails(null)
                .build();

            ptCaseService.updateLandlordDetails(ptCase, ptCaseEntity);

            verify(casePartyService, never()).updateWithLandlordDetails(any(), any());
            verify(ptCaseRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should skip updating extra support details when extraSupportDetails is null")
        void updateExtraSupportDetailsSkippedWhenNull() {
            CasePartyEntity caseParty = CasePartyEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .extraSupportDetails(null)
                .build();

            ptCaseService.updateExtraSupportDetails(ptCase, caseParty);

            verify(casePartyRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should preserve extra support details when null in extraSupportDetails")
        void updateExtraSupportDetailsPreservesDetailsWhenNull() {
            CasePartyEntity caseParty = CasePartyEntity.builder()
                .extraSupportRequired(YesOrNo.YES)
                .extraSupportRequiredDetails("Existing details")
                .build();
            ExtraSupportDetails extraSupportDetails = ExtraSupportDetails.builder()
                .extraSupportRequired(YesOrNo.YES)
                .build();
            PTCase ptCase = PTCase.builder()
                .extraSupportDetails(extraSupportDetails)
                .build();

            ptCaseService.updateExtraSupportDetails(ptCase, caseParty);

            assertThat(caseParty.getExtraSupportRequired()).isEqualTo(YesOrNo.YES);
            assertThat(caseParty.getExtraSupportRequiredDetails()).isEqualTo("Existing details");
            verify(casePartyRepository).save(caseParty);
        }

        @Test
        @DisplayName("Should update tenancy agreement details when tenancyAgreementDetails is present")
        void updateTenancyAgreementDetailsSuccess() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            TenancyAgreementDetails tenancyAgreementDetails = TenancyAgreementDetails.builder().build();
            PTCase ptCase = PTCase.builder()
                .tenancyAgreementDetails(tenancyAgreementDetails)
                .build();

            ptCaseService.updateTenancyAgreementDetails(ptCase, ptCaseEntity);

            verify(tenancyDetailsService).updateWithTenancyAgreementDetails(ptCaseEntity, tenancyAgreementDetails);
            verify(documentService).updateDocumentsForTenancyAgreementDetails(tenancyAgreementDetails, ptCaseEntity);
        }

        @Test
        @DisplayName("Should update landlord details when landlordDetails is present")
        void updateLandlordDetailsSuccess() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            LandlordDetails landlordDetails = LandlordDetails.builder()
                .hasRepresentative(YesNoNotSure.YES)
                .build();
            PTCase ptCase = PTCase.builder()
                .landlordDetails(landlordDetails)
                .build();

            ptCaseService.updateLandlordDetails(ptCase, ptCaseEntity);

            verify(casePartyService).updateWithLandlordDetails(ptCaseEntity, landlordDetails);
        }

        @Test
        @DisplayName("Should update extra support details and save")
        void updateExtraSupportDetailsSuccess() {
            CasePartyEntity caseParty = CasePartyEntity.builder().build();
            ExtraSupportDetails extraSupportDetails = ExtraSupportDetails.builder()
                .extraSupportRequired(YesOrNo.YES)
                .extraSupportRequiredDetails("Help")
                .build();
            PTCase ptCase = PTCase.builder()
                .extraSupportDetails(extraSupportDetails)
                .build();

            ptCaseService.updateExtraSupportDetails(ptCase, caseParty);

            assertThat(caseParty.getExtraSupportRequired()).isEqualTo(YesOrNo.YES);
            assertThat(caseParty.getExtraSupportRequiredDetails()).isEqualTo("Help");
            verify(casePartyRepository).save(caseParty);
        }

        @Test
        @DisplayName("Should reset extra support details to null when extra support required is NO")
        void updateExtraSupportDetailsResetsDetailsWhenNo() {
            CasePartyEntity caseParty = CasePartyEntity.builder()
                .extraSupportRequired(YesOrNo.YES)
                .extraSupportRequiredDetails("Existing details")
                .build();
            ExtraSupportDetails extraSupportDetails = ExtraSupportDetails.builder()
                .extraSupportRequired(YesOrNo.NO)
                .extraSupportRequiredDetails("Some details")
                .build();
            PTCase ptCase = PTCase.builder()
                .extraSupportDetails(extraSupportDetails)
                .build();

            ptCaseService.updateExtraSupportDetails(ptCase, caseParty);

            assertThat(caseParty.getExtraSupportRequired()).isEqualTo(YesOrNo.NO);
            assertThat(caseParty.getExtraSupportRequiredDetails()).isNull();
            verify(casePartyRepository).save(caseParty);
        }

        @Test
        @DisplayName("Should update tenant details and save")
        void updateTenantDetailsSuccess() {
            CasePartyEntity caseParty = CasePartyEntity.builder().build();
            TenantDetails tenantDetails = TenantDetails.builder()
                .companyName("ACME")
                .referenceNumberForCommunications("12345")
                .build();
            PTCase ptCase = PTCase.builder()
                .tenantDetails(tenantDetails)
                .build();

            ptCaseService.updateTenantDetails(ptCase, caseParty);

            assertThat(caseParty.getOrganisationName()).isEqualTo("ACME");
            assertThat(caseParty.getReferenceNumberForCommunications()).isEqualTo("12345");
            verify(casePartyRepository).save(caseParty);
        }

        @Test
        @DisplayName("Should update hearing and property inspection details")
        void updateHearingOrPropertyInspectionDetailsSuccess() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            HearingPropertyInspectionDetails hearingInspectionDetails = HearingPropertyInspectionDetails.builder()
                .hearingRequested(YesOrNo.YES)
                .reasonHearingRequested("Inspection needed")
                .agreeToDecisionWithoutInspection(YesOrNo.NO)
                .noDecisionWithoutInspectionReason("Inspection needed")
                .build();
            PTCase ptCase = PTCase.builder()
                .hearingInspectionDetails(hearingInspectionDetails)
                .build();

            ptCaseService.updateHearingOrPropertyInspectionDetails(ptCase, ptCaseEntity);

            verify(ptCaseRepository).save(ptCaseEntity);
            verify(casePropertyDetailsService).updateWithPropertyInspectionDetails(
                ptCaseEntity,
                hearingInspectionDetails
            );
        }

        @Test
        @DisplayName("Should update notice of rent increase details and documents when details present")
        void updateNoticeOfRentIncreaseDetailsSuccess() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            NoticeOfRentIncreaseDetails noticeDetails = NoticeOfRentIncreaseDetails.builder()
                .receivedLandlordNoticeProposingNewRent(YesOrNo.YES)
                .noticeLegallyValid(YesOrNo.NO)
                .rentIncreaseToCauseHardship(YesOrNo.YES)
                .rentIncreaseToCauseHardshipDetails("Hardship")
                .build();
            PTCase ptCase = PTCase.builder()
                .noticeOfRentIncreaseDetails(noticeDetails)
                .build();

            ptCaseService.updateNoticeOfRentIncreaseDetails(ptCase, ptCaseEntity);

            verify(noticeOfRentIncreaseService).updateNoticeOfRentIncreaseDetails(noticeDetails, ptCaseEntity);
            verify(documentService).updateDocumentsForNoticeOfRentIncrease(noticeDetails, ptCaseEntity);
        }

        @Test
        @DisplayName("Should update landlord response when landlordResponse present")
        void updateLandlordResponseSuccess() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            CasePartyEntity landlord = CasePartyEntity.builder()
                .casePartyRole(PartyRole.LANDLORD)
                .phoneNumberForCalls("09876543210")
                .build();
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.LANDLORD))
                .thenReturn(Optional.of(landlord));

            LandlordResponse landlordResponse = LandlordResponse.builder()
                .respondToTenantAnswersAboutTenancyDetails(YesOrNo.YES)
                .respondToTenantAnswersAboutTenancyDetailsDescription("Tenancy started in March")
                .landlordPhoneNumber("01234567890")
                .build();
            PTCase ptCase = PTCase.builder()
                .landlordResponse(landlordResponse)
                .build();

            ptCaseService.updateLandlordResponse(ptCase, ptCaseEntity);

            verify(respondentPropertyDetailsService).updateLandlordResponse(landlordResponse, ptCaseEntity);
            verify(casePartyService).updateLandlordWithLandlordResponse(landlordResponse, landlord);
        }

        @Test
        @DisplayName("Should update contact preferences and phone numbers on case party")
        void updateContactPreferencesSuccess() {
            CasePartyEntity caseParty = CasePartyEntity.builder().build();
            ApplicantContactPreferences preferences = ApplicantContactPreferences.builder()
                .textUpdates(YesOrNo.YES)
                .phoneNumberForCalls("01234567890")
                .textUpdatesPhoneNumber("07123456789")
                .build();
            PTCase ptCase = PTCase.builder()
                .applicantContactPreferences(preferences)
                .build();

            ptCaseService.updateContactPreferences(ptCase, caseParty);

            assertThat(caseParty.getTextUpdates()).isEqualTo(YesOrNo.YES);
            assertThat(caseParty.getPhoneNumberForCalls()).isEqualTo("01234567890");
            assertThat(caseParty.getTextUpdatesPhoneNumber()).isEqualTo("07123456789");
            verify(casePartyRepository).save(caseParty);
        }

        @Test
        @DisplayName("Should update property details when propertyDetails is present")
        void updatePropertyDetailsSuccess() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            CasePartyEntity caseParty = CasePartyEntity.builder().build();
            PropertyDetails propertyDetails = PropertyDetails.builder()
                .addressLine1("10 High Street")
                .addressLine2("Flat 2")
                .postTown("London")
                .county("Greater London")
                .postcode("SW1A 1AA")
                .build();
            PTCase ptCase = PTCase.builder()
                .propertyDetails(propertyDetails)
                .build();

            ptCaseService.updatePropertyDetails(ptCase, ptCaseEntity, caseParty);

            ArgumentCaptor<PartyDetails> partyDetailsCaptor = ArgumentCaptor.forClass(PartyDetails.class);
            verify(addressService).updatePropertyAddress(partyDetailsCaptor.capture(), eq(caseParty), eq(ptCaseEntity));
            PartyDetails captured = partyDetailsCaptor.getValue();
            assertThat(captured.getAddressLine1()).isEqualTo("10 High Street");
            assertThat(captured.getAddressLine2()).isEqualTo("Flat 2");
            assertThat(captured.getPostTown()).isEqualTo("London");
            assertThat(captured.getCounty()).isEqualTo("Greater London");
            assertThat(captured.getPostcode()).isEqualTo("SW1A 1AA");

            verify(tenancyDetailsService).updateWithPropertyDetails(ptCaseEntity, propertyDetails);
            verify(casePropertyDetailsService).updateWithPropertyDetails(ptCaseEntity, propertyDetails);
            verify(documentService).updateDocumentsForPropertyDetails(propertyDetails, ptCaseEntity);
        }

        @Test
        @DisplayName("Should remove mobile phone number when text updates is NO")
        void updateContactPreferencesRemovesTextUpdatesPhoneNumberWhenTextUpdatesNo() {
            CasePartyEntity caseParty = CasePartyEntity.builder()
                .phoneNumberForCalls("01234567890")
                .textUpdatesPhoneNumber("07123456789")
                .build();
            ApplicantContactPreferences preferences = ApplicantContactPreferences.builder()
                .phoneNumberForCalls("09876543210")
                .textUpdates(YesOrNo.NO)
                .textUpdatesPhoneNumber("07123456789")
                .build();
            PTCase ptCase = PTCase.builder()
                .applicantContactPreferences(preferences)
                .build();

            ptCaseService.updateContactPreferences(ptCase, caseParty);

            assertThat(caseParty.getTextUpdates()).isEqualTo(YesOrNo.NO);
            assertThat(caseParty.getPhoneNumberForCalls()).isEqualTo("09876543210");
            assertThat(caseParty.getTextUpdatesPhoneNumber()).isNull();
            verify(casePartyRepository).save(caseParty);
        }
    }

    @Nested
    @Order(3)
    class PTCaseServiceTestNullPropertiesDoNotApplyChanges {
        @Test
        @DisplayName("Should skip updating rent details when rentDetails is null")
        void updateRentDetailsSkippedWhenNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .rentDetails(null)
                .build();

            ptCaseService.updateRentDetails(ptCase, ptCaseEntity);

            verify(tenancyDetailsService, never()).updateWithRentDetails(any(), any());
            verify(casePropertyDetailsService, never()).updateWithRentDetails(any(), any());
            verify(documentService, never()).updateDocumentsForRentDetails(any(), any());
        }

        @Test
        @DisplayName("Should delegate landlord response when phone number is null")
        void updateLandlordResponseDelegatesWhenPhoneNumberNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            CasePartyEntity landlord = CasePartyEntity.builder()
                .casePartyRole(PartyRole.LANDLORD)
                .phoneNumberForCalls("09876543210")
                .build();
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.LANDLORD))
                .thenReturn(Optional.of(landlord));

            LandlordResponse landlordResponse = LandlordResponse.builder().build();
            PTCase ptCase = PTCase.builder().landlordResponse(landlordResponse).build();

            ptCaseService.updateLandlordResponse(ptCase, ptCaseEntity);

            verify(respondentPropertyDetailsService).updateLandlordResponse(landlordResponse, ptCaseEntity);
            verify(casePartyService).updateLandlordWithLandlordResponse(landlordResponse, landlord);
        }

        @Test
        @DisplayName("Should save landlord extra support details when extra support is required")
        void updateLandlordResponseSavesExtraSupportWhenYes() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            CasePartyEntity landlord = CasePartyEntity.builder().casePartyRole(PartyRole.LANDLORD).build();
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.LANDLORD))
                .thenReturn(Optional.of(landlord));

            PTCase ptCase = PTCase.builder()
                .landlordResponse(LandlordResponse.builder()
                                      .extraSupportRequired(YesOrNo.YES)
                                      .extraSupportRequiredDetails("Documents in large print")
                                      .build())
                .build();

            ptCaseService.updateLandlordResponse(ptCase, ptCaseEntity);

            assertThat(landlord.getExtraSupportRequired()).isEqualTo(YesOrNo.YES);
            assertThat(landlord.getExtraSupportRequiredDetails()).isEqualTo("Documents in large print");
        }

        @Test
        @DisplayName("Should clear saved landlord extra support details when extra support changes to No")
        void updateLandlordResponseClearsExtraSupportDetailsWhenNo() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            CasePartyEntity landlord = CasePartyEntity.builder()
                .casePartyRole(PartyRole.LANDLORD)
                .extraSupportRequired(YesOrNo.YES)
                .extraSupportRequiredDetails("Documents in large print")
                .build();
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.LANDLORD))
                .thenReturn(Optional.of(landlord));

            PTCase ptCase = PTCase.builder()
                .landlordResponse(LandlordResponse.builder().extraSupportRequired(YesOrNo.NO).build())
                .build();

            ptCaseService.updateLandlordResponse(ptCase, ptCaseEntity);

            assertThat(landlord.getExtraSupportRequired()).isEqualTo(YesOrNo.NO);
            assertThat(landlord.getExtraSupportRequiredDetails()).isNull();
        }

    }

    @Nested
    @Order(3)
    class PTCaseServiceTestNullPropertiesDoNotApplyChanges {
        @Test
        @DisplayName("Should skip updating rent details when rentDetails is null")
        void updateRentDetailsSkippedWhenNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .rentDetails(null)
                .build();

            ptCaseService.updateRentDetails(ptCase, ptCaseEntity);

            verify(tenancyDetailsService, never()).updateWithRentDetails(any(), any());
            verify(casePropertyDetailsService, never()).updateWithRentDetails(any(), any());
            verify(documentService, never()).updateDocumentsForRentDetails(any(), any());
        }

        @Test
        @DisplayName("Should delegate landlord response when phone number is null")
        void updateLandlordResponseDelegatesWhenPhoneNumberNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            CasePartyEntity landlord = CasePartyEntity.builder()
                .casePartyRole(PartyRole.LANDLORD)
                .phoneNumber("09876543210")
                .build();
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.LANDLORD))
                .thenReturn(Optional.of(landlord));

            LandlordResponse landlordResponse = LandlordResponse.builder().build();
            PTCase ptCase = PTCase.builder().landlordResponse(landlordResponse).build();

            ptCaseService.updateLandlordResponse(ptCase, ptCaseEntity);

            verify(respondentPropertyDetailsService).updateLandlordResponse(landlordResponse, ptCaseEntity);
            verify(casePartyService).updateLandlordWithLandlordResponse(landlordResponse, landlord);
        }

        @Test
        @DisplayName("Should skip updating landlord response when landlordResponse is null")
        void updateLandlordResponseSkippedWhenNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .landlordResponse(null)
                .build();

            ptCaseService.updateLandlordResponse(ptCase, ptCaseEntity);

            verify(respondentPropertyDetailsService, never()).updateLandlordResponse(any(), any());
            verify(casePartyService, never()).updateLandlordWithLandlordResponse(any(), any());
        }

        @Test
        @DisplayName("Should skip updating landlord response when landlord party is null")
        void updateLandlordResponseSkippedWhenLandlordPartyNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.LANDLORD))
                .thenReturn(Optional.empty());

            LandlordResponse landlordResponse = LandlordResponse.builder()
                .respondToTenantAnswersAboutTenancyDetails(YesOrNo.YES)
                .respondToTenantAnswersAboutTenancyDetailsDescription("Tenancy started in March")
                .landlordPhoneNumber("01234567890")
                .build();
            PTCase ptCase = PTCase.builder()
                .landlordResponse(landlordResponse)
                .build();

            ptCaseService.updateLandlordResponse(ptCase, ptCaseEntity);

            verify(respondentPropertyDetailsService, never()).updateLandlordResponse(any(), any());
            verify(casePartyService, never()).updateLandlordWithLandlordResponse(any(), any());
        }

        @Test
        @DisplayName("Should skip updating contact preferences when applicantContactPreferences is null")
        void updateContactPreferencesSkippedWhenNull() {
            CasePartyEntity caseParty = CasePartyEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .applicantContactPreferences(null)
                .build();

            ptCaseService.updateContactPreferences(ptCase, caseParty);

            verify(casePartyRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should skip updating tenant details when tenantDetails is null")
        void updateTenantDetailsSkippedWhenNull() {
            CasePartyEntity caseParty = CasePartyEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .tenantDetails(null)
                .build();

            ptCaseService.updateTenantDetails(ptCase, caseParty);

            verify(casePartyRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should skip updating hearing or property inspection details when hearingInspectionDetails null")
        void updateHearingOrPropertyInspectionDetailsSkippedWhenNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .hearingInspectionDetails(null)
                .build();

            ptCaseService.updateHearingOrPropertyInspectionDetails(ptCase, ptCaseEntity);

            verify(ptCaseRepository, never()).save(any());
            verify(casePropertyDetailsService, never()).updateWithPropertyInspectionDetails(any(), any());
        }

        @Test
        @DisplayName("Should skip updating notice of rent increase details when noticeOfRentIncreaseDetails is null")
        void updateNoticeOfRentIncreaseDetailsSkippedWhenNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .noticeOfRentIncreaseDetails(null)
                .build();

            ptCaseService.updateNoticeOfRentIncreaseDetails(ptCase, ptCaseEntity);

            verify(noticeOfRentIncreaseService, never()).updateNoticeOfRentIncreaseDetails(any(), any());
            verify(documentService, never()).updateDocumentsForNoticeOfRentIncrease(any(), any());
        }

        @Test
        @DisplayName("Should skip updating property details when propertyDetails is null")
        void updatePropertyDetailsSkippedWhenNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
            CasePartyEntity caseParty = CasePartyEntity.builder().build();
            PTCase ptCase = PTCase.builder()
                .propertyDetails(null)
                .build();

            ptCaseService.updatePropertyDetails(ptCase, ptCaseEntity, caseParty);

            verify(addressService, never()).updatePropertyAddress(any(), any(), any());
            verify(tenancyDetailsService, never()).updateWithPropertyDetails(any(), any());
            verify(casePropertyDetailsService, never()).updateWithPropertyDetails(any(), any());
            verify(documentService, never()).updateDocumentsForPropertyDetails(any(), any());
        }

        @Test
        @DisplayName("Should preserve existing applicant names and email when null in updateCase")
        void updateCasePreservesExistingApplicantDetailsWhenNull() {
            long caseReference = 1234567890123456L;

            CasePartyEntity applicantCaseParty = CasePartyEntity.builder()
                .firstName("ExistingFirst")
                .lastName("ExistingLast")
                .emailAddress("existing@example.com")
                .build();
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
                .caseReference(caseReference)
                .build();

            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.APPLICANT))
                .thenReturn(Optional.of(applicantCaseParty));

            PTCase ptCase = PTCase.builder().build();

            ptCaseService.updateCase(caseReference, ptCase);

            assertThat(applicantCaseParty.getFirstName()).isEqualTo("ExistingFirst");
            assertThat(applicantCaseParty.getLastName()).isEqualTo("ExistingLast");
            assertThat(applicantCaseParty.getEmailAddress()).isEqualTo("existing@example.com");
            verify(casePartyRepository).save(applicantCaseParty);
        }

        @Test
        @DisplayName("Should preserve tenant details when null in tenantDetails")
        void updateTenantDetailsPreservesDetailsWhenNull() {
            CasePartyEntity caseParty = CasePartyEntity.builder()
                .organisationName("ExistingOrg")
                .referenceNumberForCommunications("EXISTING-REF")
                .build();
            TenantDetails tenantDetails = TenantDetails.builder().build();
            PTCase ptCase = PTCase.builder()
                .tenantDetails(tenantDetails)
                .build();

            ptCaseService.updateTenantDetails(ptCase, caseParty);

            assertThat(caseParty.getOrganisationName()).isEqualTo("ExistingOrg");
            assertThat(caseParty.getReferenceNumberForCommunications()).isEqualTo("EXISTING-REF");
            verify(casePartyRepository).save(caseParty);
        }
    }

    @Nested
    @Order(4)
    class PTCaseServiceTestWithDocuments {
        @Test
        @DisplayName("Should upsert document fields without touching the case party")
        void shouldUpdateDocumentsOnly() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();
            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));

            PropertyDetails propertyDetails = PropertyDetails.builder().build();
            PTCase ptCase = PTCase.builder().propertyDetails(propertyDetails).build();

            ptCaseService.updateDocuments(caseReference, ptCase);

            verify(documentService).updateDocumentsForPropertyDetails(propertyDetails, ptCaseEntity);
            verify(casePartyRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should upsert tenancy agreement documents without touching the case party")
        void shouldUpdateTenancyAgreementDocumentsOnly() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();
            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));

            TenancyAgreementDetails tenancyAgreementDetails = TenancyAgreementDetails.builder().build();
            PTCase ptCase = PTCase.builder().tenancyAgreementDetails(tenancyAgreementDetails).build();

            ptCaseService.updateDocuments(caseReference, ptCase);

            verify(documentService).updateDocumentsForTenancyAgreementDetails(tenancyAgreementDetails, ptCaseEntity);
            verify(casePartyRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should upsert notice of rent increase documents without touching the case party")
        void shouldUpdateNoticeOfRentIncreaseDocumentsOnly() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();
            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));

            NoticeOfRentIncreaseDetails noticeOfRentIncreaseDetails = NoticeOfRentIncreaseDetails.builder().build();
            PTCase ptCase = PTCase.builder().noticeOfRentIncreaseDetails(noticeOfRentIncreaseDetails).build();

            ptCaseService.updateDocuments(caseReference, ptCase);

            verify(documentService).updateDocumentsForNoticeOfRentIncrease(noticeOfRentIncreaseDetails, ptCaseEntity);
            verify(casePartyRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should upsert rent details documents without touching the case party")
        void shouldUpdateRentDocumentsOnly() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();
            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));

            RentDetails rentDetails = RentDetails.builder().build();
            PTCase ptCase = PTCase.builder().rentDetails(rentDetails).build();

            ptCaseService.updateDocuments(caseReference, ptCase);

            verify(documentService).updateDocumentsForRentDetails(rentDetails, ptCaseEntity);
            verify(casePartyRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should upsert landlord response documents through the respondent document update")
        void shouldUpdateLandlordResponseDocumentsOnly() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();
            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));

            LandlordResponse landlordResponse = LandlordResponse.builder().build();
            PTCase ptCase = PTCase.builder().landlordResponse(landlordResponse).build();

            ptCaseService.updateRespondentDocuments(caseReference, ptCase);

            verify(documentService).updateDocumentsForLandlordResponse(landlordResponse, ptCaseEntity);
            verify(casePartyRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should not upsert landlord response documents through the citizen document update")
        void shouldIgnoreLandlordResponseDocumentsOnCitizenUpdate() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();
            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));

            PTCase ptCase = PTCase.builder().landlordResponse(LandlordResponse.builder().build()).build();

            ptCaseService.updateDocuments(caseReference, ptCase);

            verify(documentService, never()).updateDocumentsForLandlordResponse(any(), any());
        }

        @Test
        @DisplayName("Should return not found when updating respondent documents for a missing case")
        void updateRespondentDocumentsShouldThrowWhenCaseMissing() {
            long caseReference = 1234567890123456L;
            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.empty());

            PTCase ptCase = PTCase.builder().build();

            assertThatThrownBy(() -> ptCaseService.updateRespondentDocuments(caseReference, ptCase))
                .isInstanceOf(CaseNotFoundException.class);
        }

        @Test
        @DisplayName("Should never delete a document while updating the case")
        void updateShouldNeverDeleteDocuments() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();
            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));

            ptCaseService.updateDocuments(
                caseReference, PTCase.builder()
                    .propertyDetails(PropertyDetails.builder().build())
                    .build()
            );

            verify(documentService, never()).deleteDocument(anyLong(), anyLong());
        }

        @Test
        @DisplayName("Should validate the documents against what the case held before the update")
        void updateDocumentsReturnsUploadLimitErrors() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();
            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCaseEntity));
            Map<Long, String> before = Map.of(1L, "http://dm-store/documents/1");
            when(documentUploadValidator.snapshot(caseReference)).thenReturn(before);
            when(documentUploadValidator.errors(caseReference, before)).thenReturn(List.of("totalTooLarge"));

            List<String> errors = ptCaseService.updateDocuments(
                caseReference, PTCase.builder()
                    .propertyDetails(PropertyDetails.builder().build())
                    .build()
            );

            assertThat(errors).containsExactly("totalTooLarge");
            InOrder inOrder = inOrder(documentUploadValidator, documentService);
            inOrder.verify(documentUploadValidator).snapshot(caseReference);
            inOrder.verify(documentService).updateDocumentsForPropertyDetails(any(), any());
            inOrder.verify(documentUploadValidator).errors(caseReference, before);
        }

        @Test
        @DisplayName("Should delete the document named by the control field, scoped to the case")
        void shouldDeleteNamedDocument() {
            long caseReference = 1234567890123456L;

            ptCaseService.deleteDocument(caseReference, PTCase.builder().documentIdToDelete("42").build());

            verify(documentService).deleteDocument(42L, caseReference);
            verify(ptCaseRepository, never()).findByCaseReference(anyLong());
        }

        @Test
        @DisplayName("Should reject a delete that names no document")
        void shouldRejectDeleteWithoutDocumentId() {
            PTCase ptCase = PTCase.builder().build();

            assertThatThrownBy(() -> ptCaseService.deleteDocument(1234567890123456L, ptCase))
                .isInstanceOf(IllegalArgumentException.class);

            verify(documentService, never()).deleteDocument(anyLong(), anyLong());
        }

        @Test
        @DisplayName("Should only let a respondent delete respondent documents")
        void shouldDeleteNamedRespondentDocumentOfRespondentTypesOnly() {
            long caseReference = 1234567890123456L;

            ptCaseService.deleteRespondentDocument(caseReference, PTCase.builder().documentIdToDelete("42").build());

            verify(documentService).deleteDocument(
                42L,
                caseReference,
                Set.of(
                    DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS,
                    DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_PROPERTY_DETAILS,
                    DocumentType.EVIDENCE_SUPPORTING_RESPONDENT_PROPOSED_RENT_AND_REASONS
                )
            );
            verify(documentService, never()).deleteDocument(anyLong(), anyLong());
        }

        @Test
        @DisplayName("Should reject a respondent delete that names no document")
        void shouldRejectRespondentDeleteWithoutDocumentId() {
            PTCase ptCase = PTCase.builder().build();

            assertThatThrownBy(() -> ptCaseService.deleteRespondentDocument(1234567890123456L, ptCase))
                .isInstanceOf(IllegalArgumentException.class);

            verify(documentService, never()).deleteDocument(anyLong(), anyLong(), any());
        }

        @Test
        @DisplayName("Should delete floor plan documents when floor plan answer is No")
        void shouldDeleteFloorPlanDocumentsWhenFloorPlanAnswerIsNo() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(CASE_REFERENCE).build();
            PTCase ptCase = PTCase.builder()
                .propertyDetails(PropertyDetails.builder()
                                     .propertyFloorPlanAvailable(YesOrNo.NO)
                                     .anyTenantsMadePropertyRepairs(YesNoNotSure.YES)
                                     .build())
                .build();

            ptCaseService.updatePropertyDetails(ptCase, ptCaseEntity, CasePartyEntity.builder().build());

            verify(documentService).deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.PROPERTY_FLOOR_PLAN);
        }

        @Test
        @DisplayName("Should delete repairs evidence when repairs answer is No")
        void shouldDeleteRepairsEvidenceWhenRepairsAnswerIsNo() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(CASE_REFERENCE).build();
            PTCase ptCase = PTCase.builder()
                .propertyDetails(PropertyDetails.builder()
                                     .propertyFloorPlanAvailable(YesOrNo.YES)
                                     .anyTenantsMadePropertyRepairs(YesNoNotSure.NO)
                                     .build())
                .build();

            ptCaseService.updatePropertyDetails(ptCase, ptCaseEntity, CasePartyEntity.builder().build());

            verify(documentService).deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.TENANT_REPAIRS_EVIDENCE);
        }

        @Test
        @DisplayName("Should delete the tenancy agreement when tenancy agreement answer is No")
        void shouldDeleteTenancyAgreementWhenTenancyAgreementAnswerIsNo() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(CASE_REFERENCE).build();
            PTCase ptCase = PTCase.builder()
                .tenancyAgreementDetails(TenancyAgreementDetails.builder()
                                             .copyOfTenancyAgreement(YesOrNo.NO)
                                             .build())
                .build();

            ptCaseService.updateTenancyAgreementDetails(ptCase, ptCaseEntity);

            verify(documentService).deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.TENANCY_AGREEMENT);
        }

        @Test
        @DisplayName("Should delete the landlord's notice when received notice answer is No")
        void shouldDeleteLandlordsNoticeWhenReceivedNoticeAnswerIsNo() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(CASE_REFERENCE).build();
            PTCase ptCase = PTCase.builder()
                .noticeOfRentIncreaseDetails(NoticeOfRentIncreaseDetails.builder()
                                                 .receivedLandlordNoticeProposingNewRent(YesOrNo.NO)
                                                 .build())
                .build();

            ptCaseService.updateNoticeOfRentIncreaseDetails(ptCase, ptCaseEntity);

            verify(documentService).deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.NEW_RENT_INCREASE_NOTICE);
        }

        @Test
        @DisplayName("Should delete notice not legally valid evidence when notice is legally valid")
        void shouldDeleteNoticeNotLegallyValidEvidenceWhenNoticeIsLegallyValid() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(CASE_REFERENCE).build();
            PTCase ptCase = PTCase.builder()
                .noticeOfRentIncreaseDetails(NoticeOfRentIncreaseDetails.builder()
                                                 .receivedLandlordNoticeProposingNewRent(YesOrNo.YES)
                                                 .noticeLegallyValid(YesOrNo.YES)
                                                 .build())
                .build();

            ptCaseService.updateNoticeOfRentIncreaseDetails(ptCase, ptCaseEntity);

            verify(documentService).deleteDocumentsOfTypeForCase(
                ptCaseEntity,
                DocumentType.NOTICE_NOT_LEGALLY_VALID_EVIDENCE
            );
        }

        @Test
        @DisplayName("Should delete hardship evidence when hardship answer is No")
        void shouldDeleteHardshipEvidenceWhenHardshipAnswerIsNo() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(CASE_REFERENCE).build();
            PTCase ptCase = PTCase.builder()
                .noticeOfRentIncreaseDetails(NoticeOfRentIncreaseDetails.builder()
                                                 .noticeLegallyValid(YesOrNo.NO)
                                                 .rentIncreaseToCauseHardship(YesOrNo.NO)
                                                 .build())
                .build();

            ptCaseService.updateNoticeOfRentIncreaseDetails(ptCase, ptCaseEntity);

            verify(documentService).deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.HARDSHIP_EVIDENCE);
        }

        @Test
        @DisplayName("Should delete tenancy details evidence when landlord does not respond to tenancy details")
        void shouldDeleteTenancyDetailsEvidenceWhenLandlordDoesNotRespond() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(CASE_REFERENCE).build();
            givenLandlordOnCase(ptCaseEntity);
            PTCase ptCase = PTCase.builder()
                .landlordResponse(LandlordResponse.builder()
                                      .respondToTenantAnswersAboutTenancyDetails(YesOrNo.NO)
                                      .build())
                .build();

            ptCaseService.updateLandlordResponse(ptCase, ptCaseEntity);

            verify(documentService).deleteDocumentsOfTypeForCase(
                ptCaseEntity,
                DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS
            );
        }

        private void givenLandlordOnCase(PTCaseEntity ptCaseEntity) {
            when(casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.LANDLORD))
                .thenReturn(Optional.of(CasePartyEntity.builder().casePartyRole(PartyRole.LANDLORD).build()));
        }
    }

    @Nested
    @Order(5)
    class PTCaseServiceTestFetchCaseReference {
        @Test
        @DisplayName("Should return the case when one exists for the case reference")
        void fetchCaseByCaseReferenceReturnsCase() {
            long caseReference = 1234567890123456L;
            PTCaseEntity ptCase = PTCaseEntity.builder().id(10L).caseReference(caseReference).build();

            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.of(ptCase));

            Optional<PTCaseEntity> result = ptCaseService.fetchCaseByCaseReference(caseReference);

            assertThat(result).containsSame(ptCase);
        }

        @Test
        @DisplayName("Should return an empty Optional when no case exists for the case reference")
        void fetchCaseByCaseReferenceReturnsEmptyWhenNotFound() {
            long caseReference = 1234567890123456L;

            when(ptCaseRepository.findByCaseReference(caseReference)).thenReturn(Optional.empty());

            Optional<PTCaseEntity> result = ptCaseService.fetchCaseByCaseReference(caseReference);

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @Order(6)
    class PTCaseServiceTestUpdateHelpWithFeesDetails {
        private static final String REFERENCE = "HWF-A1B-23C";

        @Test
        @DisplayName("Should skip updating help with fees when helpWithFeesDetails is null")
        void skippedWhenNull() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();

            ptCaseService.updateHelpWithFeesDetails(PTCase.builder().build(), ptCaseEntity);

            assertThat(ptCaseEntity.getApplicationFee()).isNull();
            verify(ptCaseRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should create the application fee and help with fees when neither exists")
        void createsApplicationFeeAndHelpWithFees() {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();

            update(ptCaseEntity, YesOrNo.YES, YesOrNo.YES, REFERENCE);

            ApplicationFeeEntity applicationFee = ptCaseEntity.getApplicationFee();
            assertThat(applicationFee.getRequestReference()).isNull();
            assertThat(applicationFee.getHelpWithFees().getApplicationFee()).isSameAs(applicationFee);
            assertHelpWithFees(ptCaseEntity, YesOrNo.YES, YesOrNo.YES, REFERENCE);
            verify(ptCaseRepository).save(ptCaseEntity);
        }

        @Test
        @DisplayName("Should reuse the existing rows and keep answers that were not sent")
        void reusesExistingRowsAndKeepsUnsentAnswers() {
            PTCaseEntity ptCaseEntity = caseWithHelpWithFees(YesOrNo.YES, YesOrNo.NO, null);
            ApplicationFeeEntity applicationFee = ptCaseEntity.getApplicationFee();
            FeeHelpWithFeesEntity helpWithFees = applicationFee.getHelpWithFees();

            update(ptCaseEntity, null, null, REFERENCE);

            assertThat(ptCaseEntity.getApplicationFee()).isSameAs(applicationFee);
            assertThat(applicationFee.getHelpWithFees()).isSameAs(helpWithFees);
            assertHelpWithFees(ptCaseEntity, YesOrNo.YES, YesOrNo.NO, REFERENCE);
        }

        @Test
        @DisplayName("Should save the reference number when the applicant had not already applied")
        void savesReferenceWhenNotAlreadyApplied() {
            PTCaseEntity ptCaseEntity = caseWithHelpWithFees(YesOrNo.YES, YesOrNo.YES, "HWF-OLD-REF");

            update(ptCaseEntity, YesOrNo.YES, YesOrNo.NO, REFERENCE);

            assertHelpWithFees(ptCaseEntity, YesOrNo.YES, YesOrNo.NO, REFERENCE);
        }

        @Test
        @DisplayName("Should clear later answers when help with fees is no longer needed")
        void clearsLaterAnswersWhenNotNeeded() {
            PTCaseEntity ptCaseEntity = caseWithHelpWithFees(YesOrNo.YES, YesOrNo.YES, REFERENCE);

            update(ptCaseEntity, YesOrNo.NO, YesOrNo.YES, REFERENCE);

            assertHelpWithFees(ptCaseEntity, YesOrNo.NO, null, null);
        }

        private void update(PTCaseEntity ptCaseEntity, YesOrNo needed, YesOrNo applied, String reference) {
            PTCase ptCase = PTCase.builder()
                .helpWithFeesDetails(HelpWithFeesDetails.builder()
                                         .needHelpWithFees(needed)
                                         .appliedForHelpWithFees(applied)
                                         .referenceNumber(reference)
                                         .build())
                .build();

            ptCaseService.updateHelpWithFeesDetails(ptCase, ptCaseEntity);
        }

        private PTCaseEntity caseWithHelpWithFees(YesOrNo needed, YesOrNo applied, String reference) {
            ApplicationFeeEntity applicationFee = ApplicationFeeEntity.builder().build();
            applicationFee.setHelpWithFees(FeeHelpWithFeesEntity.builder()
                                               .needHelpWithFees(needed)
                                               .appliedForHelpWithFees(applied)
                                               .referenceNumber(reference)
                                               .applicationFee(applicationFee)
                                               .build());
            return PTCaseEntity.builder().applicationFee(applicationFee).build();
        }

        private void assertHelpWithFees(PTCaseEntity ptCaseEntity, YesOrNo needed, YesOrNo applied, String reference) {
            FeeHelpWithFeesEntity helpWithFees = ptCaseEntity.getApplicationFee().getHelpWithFees();
            assertThat(helpWithFees.getNeedHelpWithFees()).isEqualTo(needed);
            assertThat(helpWithFees.getAppliedForHelpWithFees()).isEqualTo(applied);
            assertThat(helpWithFees.getReferenceNumber()).isEqualTo(reference);
        }
    }
}
