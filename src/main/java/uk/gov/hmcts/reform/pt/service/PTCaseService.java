package uk.gov.hmcts.reform.pt.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.domain.ApplicantContactPreferences;
import uk.gov.hmcts.reform.pt.ccd.domain.DocumentType;
import uk.gov.hmcts.reform.pt.ccd.domain.RentDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.ExtraSupportDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.HearingPropertyInspectionDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.HelpWithFeesDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordResponse;
import uk.gov.hmcts.reform.pt.ccd.domain.NoticeOfRentIncreaseDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyRole;
import uk.gov.hmcts.reform.pt.ccd.domain.PropertyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyAgreementDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.TenantDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.YesNoNotSure;
import uk.gov.hmcts.reform.pt.entity.ApplicationFeeEntity;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.FeeHelpWithFeesEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.exception.CaseNotFoundException;
import uk.gov.hmcts.reform.pt.repository.CasePartyRepository;
import uk.gov.hmcts.reform.pt.repository.PTCaseRepository;
import uk.gov.hmcts.reform.pt.repository.CasePartyAccessRepository;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static uk.gov.hmcts.reform.pt.util.NullSafeSetter.setIfAnswerIs;
import static uk.gov.hmcts.reform.pt.util.NullSafeSetter.setIfElseNull;
import static uk.gov.hmcts.reform.pt.util.NullSafeSetter.setIfNotNull;

@Service
@AllArgsConstructor
public class PTCaseService {

    // A respondent can only remove the documents they uploaded, never the applicant's
    private static final Set<DocumentType> RESPONDENT_DOCUMENT_TYPES =
        EnumSet.of(
            DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS,
            DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_PROPERTY_DETAILS,
            DocumentType.EVIDENCE_SUPPORTING_RESPONDENT_PROPOSED_RENT_AND_REASONS
        );

    private final CasePartyService casePartyService;
    private final TenancyDetailsService tenancyDetailsService;
    private final PTCaseRepository ptCaseRepository;
    private final CasePartyRepository casePartyRepository;
    private final CasePartyAccessRepository casePartyAccessRepository;
    private final NoticeOfRentIncreaseService noticeOfRentIncreaseService;
    private final RespondentPropertyDetailsService respondentPropertyDetailsService;
    private final DocumentService documentService;
    private final CasePropertyDetailsService casePropertyDetailsService;
    private final AddressService addressService;
    private final DocumentUploadValidator documentUploadValidator;

    @Transactional
    public void createCase(
        long caseReference,
        UUID userId,
        PTCase ptCase
    ) {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .caseReference(caseReference)
            .caseSubType(ptCase.getApplicationType())
            .build();
        ptCaseRepository.save(ptCaseEntity);

        tenancyDetailsService.getTenancyDetailsOrCreateIfNotExists(ptCase.getTenancyType(), ptCaseEntity);

        casePartyService.createApplicantCaseParty(ptCaseEntity, ptCase, userId);
    }

    @Transactional(readOnly = true)
    public Optional<PTCaseEntity> fetchCaseByCaseReference(long caseReference) {
        return ptCaseRepository.findByCaseReference(caseReference);
    }

    @Transactional
    public void deleteDocumentsForCase(long caseReference) {
        documentService.findAllForCase(caseReference)
            .forEach(document -> documentService.deleteDocument(document.getId(), caseReference));
    }

    @Transactional
    public void deleteCase(long caseReference) {
        PTCaseEntity ptCaseEntity = ptCaseRepository.findByCaseReference(caseReference)
            .orElseThrow(() -> new CaseNotFoundException(caseReference));

        casePartyAccessRepository.deleteAll(casePartyAccessRepository.findAllByPtCaseCaseReference(caseReference));

        ptCaseRepository.delete(ptCaseEntity);
    }

    @Transactional
    public void updateCase(long caseReference, PTCase ptCase) {
        PTCaseEntity ptCaseEntity = ptCaseRepository.findByCaseReference(caseReference)
            .orElseThrow(() -> new CaseNotFoundException(caseReference));

        CasePartyEntity applicantCaseParty = casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.APPLICANT)
            .orElseThrow(() -> new CaseNotFoundException(caseReference));

        setIfNotNull(ptCase.getApplicantFirstName(), applicantCaseParty::setFirstName);
        setIfNotNull(ptCase.getApplicantLastName(), applicantCaseParty::setLastName);
        setIfNotNull(ptCase.getEmail(), applicantCaseParty::setEmailAddress);
        casePartyRepository.save(applicantCaseParty);

        this.updateContactPreferences(ptCase, applicantCaseParty);
        this.updateTenantDetails(ptCase, applicantCaseParty);
        this.updateHearingOrPropertyInspectionDetails(ptCase, ptCaseEntity);
        this.updateNoticeOfRentIncreaseDetails(ptCase, ptCaseEntity);
        this.updatePropertyDetails(ptCase, ptCaseEntity, applicantCaseParty);
        this.updateRentDetails(ptCase, ptCaseEntity);
        this.updateTenancyAgreementDetails(ptCase, ptCaseEntity);
        this.updateLandlordDetails(ptCase, ptCaseEntity);
        this.updateExtraSupportDetails(ptCase, applicantCaseParty);
        this.updateHelpWithFeesDetails(ptCase, ptCaseEntity);
        this.updateLandlordResponse(ptCase, ptCaseEntity);
    }

    @Transactional
    public List<String> updateDocuments(long caseReference, PTCase ptCase) {
        PTCaseEntity ptCaseEntity = ptCaseRepository.findByCaseReference(caseReference)
            .orElseThrow(() -> new CaseNotFoundException(caseReference));

        final Map<Long, String> urlsBefore = documentUploadValidator.snapshot(caseReference);

        PropertyDetails propertyDetails = ptCase.getPropertyDetails();
        if (propertyDetails != null) {
            documentService.updateDocumentsForPropertyDetails(propertyDetails, ptCaseEntity);
        }

        NoticeOfRentIncreaseDetails noticeOfRentIncreaseDetails = ptCase.getNoticeOfRentIncreaseDetails();
        if (noticeOfRentIncreaseDetails != null) {
            documentService.updateDocumentsForNoticeOfRentIncrease(noticeOfRentIncreaseDetails, ptCaseEntity);
        }

        TenancyAgreementDetails tenancyAgreementDetails = ptCase.getTenancyAgreementDetails();
        if (tenancyAgreementDetails != null) {
            documentService.updateDocumentsForTenancyAgreementDetails(tenancyAgreementDetails, ptCaseEntity);
        }

        RentDetails rentDetails = ptCase.getRentDetails();
        if (rentDetails != null) {
            documentService.updateDocumentsForRentDetails(rentDetails, ptCaseEntity);
        }

        return documentUploadValidator.errors(caseReference, urlsBefore);
    }

    @Transactional
    public List<String> updateRespondentDocuments(long caseReference, PTCase ptCase) {
        PTCaseEntity ptCaseEntity = ptCaseRepository.findByCaseReference(caseReference)
            .orElseThrow(() -> new CaseNotFoundException(caseReference));

        final Map<Long, String> urlsBefore = documentUploadValidator.snapshot(caseReference);

        LandlordResponse landlordResponse = ptCase.getLandlordResponse();
        if (landlordResponse != null) {
            documentService.updateDocumentsForLandlordResponse(landlordResponse, ptCaseEntity);
        }

        return documentUploadValidator.errors(caseReference, urlsBefore);
    }

    @Transactional
    public void deleteDocument(long caseReference, PTCase ptCase) {
        documentService.deleteDocument(documentIdToDelete(ptCase), caseReference);
    }

    @Transactional
    public void deleteRespondentDocument(long caseReference, PTCase ptCase) {
        documentService.deleteDocument(documentIdToDelete(ptCase), caseReference, RESPONDENT_DOCUMENT_TYPES);
    }

    private static long documentIdToDelete(PTCase ptCase) {
        String documentId = ptCase.getDocumentIdToDelete();
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException("No document id supplied for deletion");
        }
        return Long.parseLong(documentId);
    }

    @Transactional
    public void updateContactPreferences(PTCase ptCase, CasePartyEntity caseParty) {
        ApplicantContactPreferences contactPreferenceData = ptCase.getApplicantContactPreferences();
        if (contactPreferenceData == null) {
            return;
        }

        setIfNotNull(contactPreferenceData.getTextUpdates(), caseParty::setTextUpdates);
        caseParty.setPhoneNumberForCalls(contactPreferenceData.getPhoneNumberForCalls());
        caseParty.setTextUpdatesPhoneNumber(contactPreferenceData.getTextUpdates().toBoolean()
                                                ? contactPreferenceData.getTextUpdatesPhoneNumber()
                                                : null);

        casePartyRepository.save(caseParty);
    }

    @Transactional
    public void updateTenantDetails(PTCase ptCase, CasePartyEntity caseParty) {
        TenantDetails tenantDetails = ptCase.getTenantDetails();
        if (tenantDetails == null) {
            return;
        }

        setIfNotNull(tenantDetails.getCompanyName(), caseParty::setOrganisationName);
        setIfNotNull(
            tenantDetails.getReferenceNumberForCommunications(),
            caseParty::setReferenceNumberForCommunications
        );
        casePartyRepository.save(caseParty);
    }

    @Transactional
    public void updateHearingOrPropertyInspectionDetails(PTCase ptCase, PTCaseEntity ptCaseEntity) {
        HearingPropertyInspectionDetails hearingOrPropertyInspectionDetails = ptCase.getHearingInspectionDetails();
        if (hearingOrPropertyInspectionDetails == null) {
            return;
        }

        ptCaseRepository.save(ptCaseEntity);

        casePropertyDetailsService.updateWithPropertyInspectionDetails(ptCaseEntity,
                                                                       hearingOrPropertyInspectionDetails);
    }

    @Transactional
    public void updateNoticeOfRentIncreaseDetails(PTCase ptCase, PTCaseEntity ptCaseEntity) {
        NoticeOfRentIncreaseDetails noticeOfRentIncreaseDetails = ptCase.getNoticeOfRentIncreaseDetails();
        if (noticeOfRentIncreaseDetails == null) {
            return;
        }

        noticeOfRentIncreaseService.updateNoticeOfRentIncreaseDetails(noticeOfRentIncreaseDetails, ptCaseEntity);
        documentService.updateDocumentsForNoticeOfRentIncrease(noticeOfRentIncreaseDetails, ptCaseEntity);

        if (noticeOfRentIncreaseDetails.getReceivedLandlordNoticeProposingNewRent() == YesOrNo.NO) {
            documentService.deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.NEW_RENT_INCREASE_NOTICE);
        }

        if (noticeOfRentIncreaseDetails.getNoticeLegallyValid() == YesOrNo.YES) {
            documentService.deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.NOTICE_NOT_LEGALLY_VALID_EVIDENCE);
        }

        if (noticeOfRentIncreaseDetails.getRentIncreaseToCauseHardship() == YesOrNo.NO) {
            documentService.deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.HARDSHIP_EVIDENCE);
        }
    }

    @Transactional
    public void updateLandlordResponse(PTCase ptCase, PTCaseEntity ptCaseEntity) {
        LandlordResponse landlordResponse = ptCase.getLandlordResponse();
        CasePartyEntity landlord = casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.LANDLORD)
            .orElse(null);

        if (landlordResponse == null || landlord == null) {
            return;
        }

        respondentPropertyDetailsService.updateLandlordResponse(landlordResponse, ptCaseEntity);
        setIfNotNull(landlordResponse.getExtraSupportRequired(), landlord::setExtraSupportRequired);
        setIfAnswerIs(landlordResponse.getExtraSupportRequired(), YesOrNo.YES,
                      landlordResponse::getExtraSupportRequiredDetails, landlord::setExtraSupportRequiredDetails);
        casePartyService.updateLandlordWithLandlordResponse(landlordResponse, landlord);

        if (landlordResponse.getRespondToTenantAnswersAboutTenancyDetails() == YesOrNo.NO) {
            documentService.deleteDocumentsOfTypeForCase(
                ptCaseEntity,
                DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS
            );
        }
    }

    @Transactional
    public void updatePropertyDetails(PTCase ptCase, PTCaseEntity ptCaseEntity, CasePartyEntity caseParty) {
        PropertyDetails propertyDetails = ptCase.getPropertyDetails();
        if (propertyDetails == null) {
            return;
        }

        PartyDetails partyDetails = PartyDetails.builder()
            .addressLine1(propertyDetails.getAddressLine1())
            .addressLine2(propertyDetails.getAddressLine2())
            .postTown(propertyDetails.getPostTown())
            .county(propertyDetails.getCounty())
            .postcode(propertyDetails.getPostcode())
            .build();
        addressService.updatePropertyAddress(partyDetails, caseParty, ptCaseEntity);

        tenancyDetailsService.updateWithPropertyDetails(ptCaseEntity, propertyDetails);
        casePropertyDetailsService.updateWithPropertyDetails(ptCaseEntity, propertyDetails);
        documentService.updateDocumentsForPropertyDetails(propertyDetails, ptCaseEntity);

        if (propertyDetails.getPropertyFloorPlanAvailable() == YesOrNo.NO) {
            documentService.deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.PROPERTY_FLOOR_PLAN);
        }

        YesNoNotSure repairs = propertyDetails.getAnyTenantsMadePropertyRepairs();
        if (repairs != null && repairs != YesNoNotSure.YES) {
            documentService.deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.TENANT_REPAIRS_EVIDENCE);
        }
    }

    @Transactional
    public void updateRentDetails(PTCase ptCase, PTCaseEntity ptCaseEntity) {
        RentDetails rentDetails = ptCase.getRentDetails();
        if (rentDetails == null) {
            return;
        }

        tenancyDetailsService.updateWithRentDetails(ptCaseEntity, rentDetails);
        casePropertyDetailsService.updateWithRentDetails(ptCaseEntity, rentDetails);
        documentService.updateDocumentsForRentDetails(rentDetails, ptCaseEntity);
    }

    @Transactional
    public void updateTenancyAgreementDetails(PTCase ptCase, PTCaseEntity ptCaseEntity) {
        TenancyAgreementDetails tenancyAgreementDetails = ptCase.getTenancyAgreementDetails();
        if (tenancyAgreementDetails == null) {
            return;
        }

        tenancyDetailsService.updateWithTenancyAgreementDetails(ptCaseEntity, tenancyAgreementDetails);
        documentService.updateDocumentsForTenancyAgreementDetails(tenancyAgreementDetails, ptCaseEntity);

        if (tenancyAgreementDetails.getCopyOfTenancyAgreement() == YesOrNo.NO) {
            documentService.deleteDocumentsOfTypeForCase(ptCaseEntity, DocumentType.TENANCY_AGREEMENT);
        }
    }

    @Transactional
    public void updateLandlordDetails(PTCase ptCase, PTCaseEntity ptCaseEntity) {
        LandlordDetails landlordDetails = ptCase.getLandlordDetails();
        if (landlordDetails == null) {
            return;
        }

        casePartyService.updateWithLandlordDetails(ptCaseEntity, landlordDetails);
    }

    @Transactional
    public void updateExtraSupportDetails(PTCase ptCase, CasePartyEntity applicantParty) {
        ExtraSupportDetails extraSupportDetails = ptCase.getExtraSupportDetails();
        if (extraSupportDetails == null) {
            return;
        }

        setIfNotNull(extraSupportDetails.getExtraSupportRequired(), applicantParty::setExtraSupportRequired);
        setIfElseNull(() -> extraSupportDetails.getExtraSupportRequired() == YesOrNo.YES,
                      extraSupportDetails::getExtraSupportRequiredDetails,
                      applicantParty::setExtraSupportRequiredDetails);
        casePartyRepository.save(applicantParty);
    }

    @Transactional
    public void updateHelpWithFeesDetails(PTCase ptCase, PTCaseEntity ptCaseEntity) {
        HelpWithFeesDetails details = ptCase.getHelpWithFeesDetails();
        if (details == null) {
            return;
        }

        ApplicationFeeEntity applicationFee = ptCaseEntity.getApplicationFee();
        if (applicationFee == null) {
            applicationFee = ApplicationFeeEntity.builder().build();
            ptCaseEntity.setApplicationFee(applicationFee);
        }

        FeeHelpWithFeesEntity helpWithFees = applicationFee.getHelpWithFees();
        if (helpWithFees == null) {
            helpWithFees = FeeHelpWithFeesEntity.builder().applicationFee(applicationFee).build();
            applicationFee.setHelpWithFees(helpWithFees);
        }

        boolean helpNotNeeded = details.getNeedHelpWithFees() == YesOrNo.NO;

        setIfNotNull(details.getNeedHelpWithFees(), helpWithFees::setNeedHelpWithFees);
        setIfElseNull(() -> !helpNotNeeded,
                      details::getAppliedForHelpWithFees,
                      helpWithFees::setAppliedForHelpWithFees
        );
        setIfElseNull(() -> !helpNotNeeded, details::getReferenceNumber, helpWithFees::setReferenceNumber);

        ptCaseRepository.save(ptCaseEntity);
    }

    @Transactional(readOnly = true)
    public PTCaseEntity getCase(long caseReference) {
        return ptCaseRepository.findByCaseReference(caseReference)
            .orElseThrow(() -> new CaseNotFoundException(caseReference));
    }
}
