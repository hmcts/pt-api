package uk.gov.hmcts.reform.pt.mapper;

import lombok.experimental.UtilityClass;
import uk.gov.hmcts.reform.pt.ccd.domain.DocumentType;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyRole;
import uk.gov.hmcts.reform.pt.ccd.domain.RepresentativeType;
import uk.gov.hmcts.reform.pt.ccd.domain.State;
import uk.gov.hmcts.reform.pt.dto.ApplicationDto;
import uk.gov.hmcts.reform.pt.dto.EnrichedApplicationDto;
import uk.gov.hmcts.reform.pt.dto.ContactPreferencesDto;
import uk.gov.hmcts.reform.pt.dto.RentDetailsDto;
import uk.gov.hmcts.reform.pt.dto.DocumentDto;
import uk.gov.hmcts.reform.pt.dto.ExtraSupportDto;
import uk.gov.hmcts.reform.pt.dto.HearingInspectionDetailsDto;
import uk.gov.hmcts.reform.pt.dto.HelpWithFeesDto;
import uk.gov.hmcts.reform.pt.dto.LandlordDetailsDto;
import uk.gov.hmcts.reform.pt.dto.LandlordResponseDto;
import uk.gov.hmcts.reform.pt.dto.NoticeOfRentIncreaseDto;
import uk.gov.hmcts.reform.pt.dto.PartyDto;
import uk.gov.hmcts.reform.pt.dto.PropertyDetailsDto;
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
import uk.gov.hmcts.reform.pt.entity.RespondentPropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.entity.projection.ApplicationSummary;
import uk.gov.hmcts.reform.pt.entity.TenancyDetailsEntity;
import uk.gov.hmcts.reform.pt.exception.CaseNotFoundException;

import java.util.List;
import java.util.function.Function;

@UtilityClass
public class ApplicationMapper {
    public static ApplicationDto toDto(ApplicationSummary summary) {
        return ApplicationDto.builder()
            .caseReference(summary.getCaseReference())
            .createdDate(summary.getCreatedDate())
            .submittedOn(summary.getSubmittedDate())
            .state(summary.getState())
            .build();
    }

    public static EnrichedApplicationDto toEnrichedDto(CasePartyEntity caseParty, State state) {
        PTCaseEntity ptCase = caseParty.getPtCase();
        if (ptCase == null) {
            throw new CaseNotFoundException("Case not found for case party: " + caseParty.getId());
        }

        return EnrichedApplicationDto.builder()
            .caseReference(ptCase.getCaseReference())
            .state(state)
            .postcode(
                ptCase.getPropertyAddress() != null
                    ? ptCase.getPropertyAddress().getPostcode()
                    : "")
            .applicationType(ptCase.getCaseSubType())
            .tenancyType(get(tenancyDetailsOf(ptCase), TenancyDetailsEntity::getTenancyType))
            .applicantFirstName(caseParty.getFirstName())
            .applicantLastName(caseParty.getLastName())
            .applicantIdamUserId(caseParty.getIdamId())
            .email(caseParty.getEmailAddress())
            .applicantContactPreferences(mapContactPreferences(caseParty))
            .tenantDetails(mapTenantDetails(caseParty))
            .hearingInspectionDetails(mapHearingInspectionDetails(ptCase))
            .noticeOfRentIncreaseDetails(mapNoticeOfRentIncreaseDetails(ptCase))
            .propertyDetails(mapPropertyDetails(ptCase))
            .rentDetails(mapRentDetails(ptCase))
            .tenancyAgreementDetails(mapTenancyAgreement(ptCase))
            .extraSupportDetails(mapExtraSupportDetails(caseParty))
            .helpWithFeesDetails(mapHelpWithFeesDetails(ptCase))
            .landlordDetails(mapLandlordDetails(ptCase))
            .landlordResponse(mapLandlordResponse(ptCase))
            .createdDate(ptCase.getCreatedDate())
            .build();
    }

    public static ContactPreferencesDto mapContactPreferences(CasePartyEntity caseParty) {
        return ContactPreferencesDto.builder()
            .phoneNumber(caseParty.getPhoneNumberForCalls())
            .mobilePhoneNumber(caseParty.getTextUpdatesPhoneNumber())
            .contactByText(caseParty.getTextUpdates())
            .build();
    }

    public static TenantDetailsDto mapTenantDetails(CasePartyEntity caseParty) {
        return TenantDetailsDto.builder()
            .firstName(caseParty.getFirstName())
            .lastName(caseParty.getLastName())
            .companyName(caseParty.getOrganisationName())
            .referenceNumberForCommunications(caseParty.getReferenceNumberForCommunications())
            .pcqId(caseParty.getPcqId())
            .build();
    }

    public static HearingInspectionDetailsDto mapHearingInspectionDetails(PTCaseEntity ptCaseEntity) {
        CasePropertyDetailsEntity casePropertyDetails = ptCaseEntity.getCasePropertyDetails();

        return HearingInspectionDetailsDto.builder()
            .hearingRequested(get(casePropertyDetails, CasePropertyDetailsEntity::getDecisionWithoutHearing))
            .reasonHearingRequested(
                get(casePropertyDetails, CasePropertyDetailsEntity::getDecisionWithoutHearingReason))
            .agreeToDecisionWithoutInspection(
                get(casePropertyDetails, CasePropertyDetailsEntity::getAgreeToDecisionWithoutInspection))
            .noDecisionWithoutInspectionReason(
                get(casePropertyDetails, CasePropertyDetailsEntity::getNoDecisionWithoutInspectionReason))
            .build();
    }

    public static NoticeOfRentIncreaseDto mapNoticeOfRentIncreaseDetails(PTCaseEntity ptCaseEntity) {
        NoticeOfRentIncreaseEntity entity =
            get(ptCaseEntity.getCasePropertyDetails(), CasePropertyDetailsEntity::getNoticeOfRentIncrease);

        return NoticeOfRentIncreaseDto.builder()
            .receivedLandlordNoticeProposingNewRent(
                get(entity, NoticeOfRentIncreaseEntity::getReceivedLandlordNoticeProposingNewRent))
            .noUploadOfNoticeProposingNewRentReason(
                get(entity, NoticeOfRentIncreaseEntity::getNoUploadOfNoticeProposingNewRentReason))
            .landlordNoticeProposingNewRentDocument(
                findDocumentOfTypeAndMap(DocumentType.NEW_RENT_INCREASE_NOTICE, ptCaseEntity))
            .noticeLegallyValid(get(entity, NoticeOfRentIncreaseEntity::getNoticeLegallyValid))
            .noticeNotLegallyValidDetails(
                get(entity, NoticeOfRentIncreaseEntity::getNoticeNotLegallyValidReason))
            .noticeNotLegallyValidDocuments(
                findDocumentsOfTypeAndMap(DocumentType.NOTICE_NOT_LEGALLY_VALID_EVIDENCE, ptCaseEntity))
            .rentIncreaseToCauseHardship(
                get(entity, NoticeOfRentIncreaseEntity::getRentIncreaseToCauseHardship))
            .rentIncreaseToCauseHardshipDetails(
                get(entity, NoticeOfRentIncreaseEntity::getRentIncreaseToCauseHardshipDetails))
            .rentIncreaseHardshipDocuments(
                findDocumentsOfTypeAndMap(DocumentType.HARDSHIP_EVIDENCE, ptCaseEntity))
            .build();
    }

    public static PropertyDetailsDto mapPropertyDetails(PTCaseEntity ptCaseEntity) {
        TenancyDetailsEntity tenancyDetails = tenancyDetailsOf(ptCaseEntity);
        CasePropertyDetailsEntity casePropertyDetails = ptCaseEntity.getCasePropertyDetails();
        CasePropertyAddressEntity address = ptCaseEntity.getPropertyAddress();

        if (tenancyDetails == null && casePropertyDetails == null && address == null
            && ptCaseEntity.getDocuments().isEmpty()) {
            return null;
        }

        return PropertyDetailsDto.builder()
            .addressLine1(get(address, CasePropertyAddressEntity::getAddressLine1))
            .addressLine2(get(address, CasePropertyAddressEntity::getAddressLine2))
            .postTown(get(address, CasePropertyAddressEntity::getTownCity))
            .county(get(address, CasePropertyAddressEntity::getCounty))
            .postcode(get(address, CasePropertyAddressEntity::getPostcode))
            .propertyType(get(casePropertyDetails, CasePropertyDetailsEntity::getTypeOfPropertyRenting))
            .rentingFlatDetails(get(casePropertyDetails, CasePropertyDetailsEntity::getRentingFlatDetails))
            .rentingRoomDetails(get(casePropertyDetails, CasePropertyDetailsEntity::getRentingRoomDetails))
            .otherMethodRentingDetails(get(casePropertyDetails,
                                           CasePropertyDetailsEntity::getOtherMethodOfRentDetails))
            .propertyFloorPlanAvailable(get(casePropertyDetails,
                                            CasePropertyDetailsEntity::getPropertyFloorPlanAvailable))
            .floorPlanManualDetails(get(casePropertyDetails, CasePropertyDetailsEntity::getFloorplanManualDetails))
            .floorPlanDocuments(
                findDocumentsOfTypeAndMap(DocumentType.PROPERTY_FLOOR_PLAN, ptCaseEntity))
            .indoorFeatures(get(casePropertyDetails, CasePropertyDetailsEntity::getPropertyIndoorFeatures))
            .otherFacilitiesAvailable(get(tenancyDetails, TenancyDetailsEntity::getTenancyIncludeFacilities))
            .otherFacilitiesDetails(get(tenancyDetails, TenancyDetailsEntity::getOtherFacilitiesDetails))
            .outsidePropertyDocuments(
                findDocumentsOfTypeAndMap(DocumentType.OUTSIDE_PROPERTY, ptCaseEntity))
            .propertyRoomsDocuments(
                findDocumentsOfTypeAndMap(DocumentType.PROPERTY_ROOMS, ptCaseEntity))
            .furnitureProvidedInTenancy(
                get(tenancyDetails, TenancyDetailsEntity::getFurnitureProvidedInTenancy))
            .furnitureProvidedInTenancyDetails(
                get(tenancyDetails, TenancyDetailsEntity::getFurnitureProvidedInTenancyDetails))
            .additionalServicesProvidedInTenancy(
                get(tenancyDetails, TenancyDetailsEntity::getAdditionalServicesProvidedInTenancy))
            .additionalServicesProvidedInTenancyDetails(
                get(tenancyDetails, TenancyDetailsEntity::getAdditionalServicesProvidedInTenancyDetails))
            .sharePropertyWithLandlord(get(casePropertyDetails,
                                           CasePropertyDetailsEntity::getSharePropertyWithLandlord))
            .sharePropertyWithLandlordDetails(
                get(casePropertyDetails, CasePropertyDetailsEntity::getSharePropertyWithLandlordDetails))
            .landlordRepairsDetails(get(tenancyDetails, TenancyDetailsEntity::getLandlordRepairsDetails))
            .tenantRepairsDetails(get(tenancyDetails, TenancyDetailsEntity::getTenantRepairsDetails))
            .anyTenantsMadePropertyRepairs(
                get(tenancyDetails, TenancyDetailsEntity::getAnyTenantsMadePropertyRepairs))
            .tenantsPropertyRepairsDetails(get(tenancyDetails, TenancyDetailsEntity::getTenantsPropertyRepairsDetails))
            .repairsEvidenceDocuments(
                findDocumentsOfTypeAndMap(DocumentType.TENANT_REPAIRS_EVIDENCE, ptCaseEntity))
            .build();
    }

    public static RentDetailsDto mapRentDetails(PTCaseEntity ptCaseEntity) {
        TenancyDetailsEntity tenancyDetails = tenancyDetailsOf(ptCaseEntity);
        CasePropertyDetailsEntity casePropertyDetails = ptCaseEntity.getCasePropertyDetails();

        if (tenancyDetails == null && casePropertyDetails == null && ptCaseEntity.getDocuments().isEmpty()) {
            return null;
        }

        return RentDetailsDto.builder()
            .tribunalPreviouslyDeterminedTenancyRent(
                get(tenancyDetails, TenancyDetailsEntity::getTribunalPreviouslyDeterminedTenancyRent))
            .previousTribunalCaseReference(
                get(tenancyDetails, TenancyDetailsEntity::getPreviousTribunalCaseReference))
            .rentPaymentFrequency(get(casePropertyDetails, CasePropertyDetailsEntity::getRentPaymentFrequency))
            .rentCostWeekly(get(casePropertyDetails, CasePropertyDetailsEntity::getRentCostWeekly))
            .rentCostFortnightly(get(casePropertyDetails, CasePropertyDetailsEntity::getRentCostFortnightly))
            .rentCostMonthly(get(casePropertyDetails, CasePropertyDetailsEntity::getRentCostMonthly))
            .rentCostYearly(get(casePropertyDetails, CasePropertyDetailsEntity::getRentCostYearly))
            .rentIncludesCouncilTax(get(casePropertyDetails, CasePropertyDetailsEntity::getRentIncludesCouncilTax))
            .councilTaxFrequency(get(casePropertyDetails, CasePropertyDetailsEntity::getCouncilTaxFrequency))
            .councilTaxCostWeekly(get(casePropertyDetails, CasePropertyDetailsEntity::getCouncilTaxCostWeekly))
            .councilTaxCostFortnightly(get(casePropertyDetails,
                                           CasePropertyDetailsEntity::getCouncilTaxCostFortnightly))
            .councilTaxCostMonthly(get(casePropertyDetails, CasePropertyDetailsEntity::getCouncilTaxCostMonthly))
            .councilTaxCostYearly(get(casePropertyDetails, CasePropertyDetailsEntity::getCouncilTaxCostYearly))
            .councilTaxFrequencyAndCostDetails(
                get(casePropertyDetails, CasePropertyDetailsEntity::getCouncilTaxFrequencyAndCostDetails))
            .utilitiesPaidFrequency(get(casePropertyDetails, CasePropertyDetailsEntity::getUtilitiesPaidFrequency))
            .utilitiesCostWeekly(get(casePropertyDetails, CasePropertyDetailsEntity::getUtilitiesCostWeekly))
            .utilitiesCostFortnightly(get(casePropertyDetails, CasePropertyDetailsEntity::getUtilitiesCostFortnightly))
            .utilitiesCostMonthly(get(casePropertyDetails, CasePropertyDetailsEntity::getUtilitiesCostMonthly))
            .utilitiesCostYearly(get(casePropertyDetails, CasePropertyDetailsEntity::getUtilitiesCostYearly))
            .utilitiesPaidFrequencyAndCostDetails(
                get(casePropertyDetails, CasePropertyDetailsEntity::getUtilitiesFrequencyAndCostDetails))
            .rentInclusiveOfUtilityCharges(get(casePropertyDetails,
                                               CasePropertyDetailsEntity::getRentInclusiveOfUtilityCharges))
            .currentTenancyStartDate(get(tenancyDetails, TenancyDetailsEntity::getCurrentTenancyStartDate))
            .currentTenancyEndDate(get(tenancyDetails, TenancyDetailsEntity::getTenancyEndDate))
            .currentTenancyReplaceOriginalTenancy(
                get(tenancyDetails, TenancyDetailsEntity::getCurrentTenancyReplaceOriginalTenancy))
            .originalTenancyStartDate(get(tenancyDetails, TenancyDetailsEntity::getOriginalTenancyStartDate))
            .additionalRentalServiceChargesVary(
                get(casePropertyDetails, CasePropertyDetailsEntity::getAdditionalRentalServiceChargesVary))
            .varyingAdditionalRentalServiceChargesDetails(
                get(casePropertyDetails, CasePropertyDetailsEntity::getVaryingAdditionalRentalServiceChargesDetails))
            .anyOtherHouseholdManagementCharges(
                get(casePropertyDetails, CasePropertyDetailsEntity::getOtherHouseholdManagementCharges))
            .otherHouseholdManagementChargesDetails(
                get(casePropertyDetails, CasePropertyDetailsEntity::getOtherHouseholdManagementChargesDetails))
            .applicantSuggestedMarketRent(
                get(casePropertyDetails, CasePropertyDetailsEntity::getApplicantSuggestedMarketRent))
            .applicantSuggestedMarketRentFrequency(
                get(casePropertyDetails, CasePropertyDetailsEntity::getApplicantSuggestedMarketRentFrequency))
            .applicantSuggestedMarketRentFrequencyOther(
                get(casePropertyDetails, CasePropertyDetailsEntity::getApplicantSuggestedMarketRentFrequencyOther))
            .applicantSuggestedMarketRentReasons(
                get(casePropertyDetails, CasePropertyDetailsEntity::getApplicantSuggestedMarketRentReasons))
            .suggestedMarketRentEvidence(
                findDocumentsOfTypeAndMap(DocumentType.TENANT_PROPOSED_MARKET_RENT_EVIDENCE, ptCaseEntity))
            .additionalPropertyInfoToConsiderWhenDetermining(
                get(casePropertyDetails,
                    CasePropertyDetailsEntity::getAdditionalPropertyInfoToConsiderWhenDeterminingRent))
            .additionalPropertyInfoToConsiderWhenDeterminingDetails(
                get(casePropertyDetails,
                    CasePropertyDetailsEntity::getAdditionalPropertyInfoToConsiderWhenDeterminingRentDetails))
            .build();
    }

    public static TenancyAgreementDto mapTenancyAgreement(PTCaseEntity ptCaseEntity) {
        TenancyDetailsEntity tenancyDetails = tenancyDetailsOf(ptCaseEntity);
        if (tenancyDetails == null && ptCaseEntity.getDocuments().isEmpty()) {
            return null;
        }

        return TenancyAgreementDto.builder()
            .copyOfTenancyAgreement(get(tenancyDetails, TenancyDetailsEntity::getCopyOfTenancyAgreement))
            .noTenancyAgreementReason(get(tenancyDetails, TenancyDetailsEntity::getNoTenancyAgreementReason))
            .tenancyAgreementDocument(
                findDocumentOfTypeAndMap(DocumentType.TENANCY_AGREEMENT, ptCaseEntity))
            .build();
    }

    public static LandlordResponseDto mapLandlordResponse(PTCaseEntity ptCaseEntity) {
        RespondentPropertyDetailsEntity respondentPropertyDetails = respondentPropertyDetailsOf(ptCaseEntity);
        CasePropertyDetailsEntity casePropertyDetails = ptCaseEntity.getCasePropertyDetails();
        CasePartyEntity respondent = getPartyWithRole(ptCaseEntity, PartyRole.LANDLORD);
        List<DocumentDto> tenancyDetailsResponseEvidence =
            findDocumentsOfTypeAndMap(DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS, ptCaseEntity);
        List<DocumentDto> propertyDetailsResponseEvidence =
            findDocumentsOfTypeAndMap(DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_PROPERTY_DETAILS, ptCaseEntity);
        List<DocumentDto> proposedRentResponseEvidence =
            findDocumentsOfTypeAndMap(
                DocumentType.EVIDENCE_SUPPORTING_RESPONDENT_PROPOSED_RENT_AND_REASONS,
                ptCaseEntity
            );
        if (respondentPropertyDetails == null && respondent == null && tenancyDetailsResponseEvidence.isEmpty()
            && propertyDetailsResponseEvidence.isEmpty() && proposedRentResponseEvidence.isEmpty()) {
            return null;
        }

        return LandlordResponseDto.builder()
            .respondToTenantAnswersAboutTenancyDetails(
                get(
                    respondentPropertyDetails,
                    RespondentPropertyDetailsEntity::getRespondToTenantAnswersAboutTenancyDetails
                ))
            .respondToTenantAnswersAboutTenancyDetailsDescription(
                get(
                    respondentPropertyDetails,
                    RespondentPropertyDetailsEntity::getRespondToTenantAnswersAboutTenancyDetailsDescription
                ))
            .respondToTenantAnswersAboutPropertyDetails(
                get(
                    respondentPropertyDetails,
                    RespondentPropertyDetailsEntity::getRespondToTenantAnswersAboutPropertyDetails
                ))
            .respondToTenantAnswersAboutPropertyDetailsDescription(
                get(
                    respondentPropertyDetails,
                    RespondentPropertyDetailsEntity::getRespondToTenantAnswersAboutPropertyDetailsDescription
                ))
            .agreeWithRentProposedByTenant(
                get(respondentPropertyDetails, RespondentPropertyDetailsEntity::getAgreeWithRentProposedByTenant))
            .landlordProposedRentAmountAndReasons(
                get(
                    respondentPropertyDetails,
                    RespondentPropertyDetailsEntity::getLandlordProposedRentAmountAndReasons
                ))
            .respondToTribunalAboutTenantExperiencingHardshipAnswers(
                get(
                    respondentPropertyDetails,
                    RespondentPropertyDetailsEntity::getRespondToTribunalAboutTenantExperiencingHardshipAnswers
                ))
            .tenantsAnswersExperiencingHardshipResponse(
                get(
                    respondentPropertyDetails,
                    RespondentPropertyDetailsEntity::getTenantsAnswersExperiencingHardshipResponse
                ))
            .decisionWithoutHearing(
                get(casePropertyDetails, CasePropertyDetailsEntity::getDecisionWithoutHearing))
            .decisionWithoutHearingReason(
                get(casePropertyDetails, CasePropertyDetailsEntity::getDecisionWithoutHearingReason))
            .landlordAddressCorrect(
                get(respondentPropertyDetails, RespondentPropertyDetailsEntity::getLandlordAddressCorrect))
            .landlordPhoneNumber(get(respondent, CasePartyEntity::getPhoneNumberForCalls))
            .extraSupportRequired(get(respondent, CasePartyEntity::getExtraSupportRequired))
            .extraSupportRequiredDetails(get(respondent, CasePartyEntity::getExtraSupportRequiredDetails))
            .tenancyDetailsResponseEvidence(tenancyDetailsResponseEvidence)
            .propertyDetailsResponseEvidence(propertyDetailsResponseEvidence)
            .proposedRentResponseEvidence(proposedRentResponseEvidence)
            .build();
    }

    public static DocumentDto mapDocument(DocumentEntity entity) {
        return DocumentDto.builder()
            .id(entity.getId())
            .url(entity.getUrl())
            .binaryUrl(entity.getBinaryUrl())
            .filename(entity.getFileName())
            .contentType(entity.getContentType())
            .size(entity.getSize())
            .build();
    }

    public static LandlordDetailsDto mapLandlordDetails(PTCaseEntity ptCaseEntity) {
        CasePartyEntity landlordParty = getPartyWithRole(ptCaseEntity, PartyRole.LANDLORD);
        if (landlordParty == null) {
            return null;
        }
        CasePartyRepresentativeEntity representative =
            getRepresentativeWithType(landlordParty, RepresentativeType.LANDLORD_REPRESENTATIVE);

        return LandlordDetailsDto.builder()
            .landlord(mapParty(landlordParty))
            .hasRepresentative(landlordParty.getHasRepresentative())
            .representative(get(representative, ApplicationMapper::mapPartyRepresentative))
            .build();
    }

    public static ExtraSupportDto mapExtraSupportDetails(CasePartyEntity caseParty) {
        return ExtraSupportDto.builder()
            .extraSupportRequired(caseParty.getExtraSupportRequired())
            .extraSupportRequiredDetails(caseParty.getExtraSupportRequiredDetails())
            .build();
    }

    public static HelpWithFeesDto mapHelpWithFeesDetails(PTCaseEntity ptCaseEntity) {
        FeeHelpWithFeesEntity helpWithFees =
            get(ptCaseEntity.getApplicationFee(), ApplicationFeeEntity::getHelpWithFees);

        return HelpWithFeesDto.builder()
            .needHelpWithFees(get(helpWithFees, FeeHelpWithFeesEntity::getNeedHelpWithFees))
            .appliedForHelpWithFees(get(helpWithFees, FeeHelpWithFeesEntity::getAppliedForHelpWithFees))
            .referenceNumber(get(helpWithFees, FeeHelpWithFeesEntity::getReferenceNumber))
            .build();
    }

    public static PartyDto mapParty(CasePartyEntity entity) {
        if (entity == null) {
            return null;
        }

        CasePartyAddressEntity address = entity.getAddress();

        return PartyDto.builder()
            .firstName(entity.getFirstName())
            .lastName(entity.getLastName())
            .organisationName(entity.getOrganisationName())
            .emailAddress(entity.getEmailAddress())
            .phoneNumber(entity.getPhoneNumberForCalls())
            .pcqId(entity.getPcqId())
            .addressLine1(get(address, CasePartyAddressEntity::getAddressLine1))
            .addressLine2(get(address, CasePartyAddressEntity::getAddressLine2))
            .postTown(get(address, CasePartyAddressEntity::getTownCity))
            .county(get(address, CasePartyAddressEntity::getCounty))
            .postcode(get(address, CasePartyAddressEntity::getPostcode))
            .country(get(address, CasePartyAddressEntity::getCountry))
            .build();
    }

    public static PartyDto mapPartyRepresentative(CasePartyRepresentativeEntity representativeEntity) {
        return PartyDto.builder()
            .firstName(representativeEntity.getFirstName())
            .lastName(representativeEntity.getLastName())
            .organisationName(representativeEntity.getOrganisationName())
            .emailAddress(representativeEntity.getEmailAddress())
            .phoneNumber(representativeEntity.getPhoneNumber())
            .addressLine1(representativeEntity.getAddressLine1())
            .addressLine2(representativeEntity.getAddressLine2())
            .postTown(representativeEntity.getTownCity())
            .county(representativeEntity.getCounty())
            .postcode(representativeEntity.getPostcode())
            .country(representativeEntity.getCountry())
            .build();
    }

    public static CasePartyEntity getPartyWithRole(PTCaseEntity ptCaseEntity, PartyRole role) {
        return ptCaseEntity.getParties().stream()
            .filter(party -> party.getCasePartyRole() == role)
            .findFirst()
            .orElse(null);
    }

    public static CasePartyRepresentativeEntity getRepresentativeWithType(
        CasePartyEntity representee, RepresentativeType type) {
        return representee.getRepresentatives().stream()
            .filter(representative ->
                        representative.getRepresentativeType().getTypeName() == type)
            .findFirst()
            .orElse(null);
    }

    private static DocumentDto findDocumentOfTypeAndMap(DocumentType type, PTCaseEntity ptCaseEntity) {
        return ptCaseEntity.getDocuments().stream()
            .filter(document -> document.getDocumentType() == type)
            .findFirst()
            .map(ApplicationMapper::mapDocument)
            .orElse(null);
    }

    private static List<DocumentDto> findDocumentsOfTypeAndMap(DocumentType type, PTCaseEntity ptCaseEntity) {
        return ptCaseEntity.getDocuments().stream()
            .filter(document -> document.getDocumentType() == type)
            .map(ApplicationMapper::mapDocument)
            .toList();
    }

    private static TenancyDetailsEntity tenancyDetailsOf(PTCaseEntity ptCaseEntity) {
        return get(ptCaseEntity.getCasePropertyDetails(), CasePropertyDetailsEntity::getTenancyDetails);
    }

    private static RespondentPropertyDetailsEntity respondentPropertyDetailsOf(PTCaseEntity ptCaseEntity) {
        return get(ptCaseEntity.getCasePropertyDetails(), CasePropertyDetailsEntity::getRespondentPropertyDetails);
    }

    private static <T, R> R get(T source, Function<T, R> getter) {
        return source == null ? null : getter.apply(source);
    }
}
