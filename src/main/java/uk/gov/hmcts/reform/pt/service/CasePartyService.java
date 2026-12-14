package uk.gov.hmcts.reform.pt.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.reform.pt.ccd.domain.AddressDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordResponse;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyRole;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.repository.CasePartyRepository;
import uk.gov.hmcts.reform.pt.security.SecurityContextService;

import java.util.Optional;
import java.util.UUID;

import static uk.gov.hmcts.reform.pt.ccd.domain.PartyRole.APPLICANT;
import static uk.gov.hmcts.reform.pt.ccd.domain.PartyRole.LANDLORD;
import static uk.gov.hmcts.reform.pt.ccd.domain.RepresentativeType.LANDLORD_REPRESENTATIVE;
import static uk.gov.hmcts.reform.pt.util.NullSafeSetter.setIfNotNull;

@Service
@RequiredArgsConstructor
public class CasePartyService {

    private final CasePartyRepository casePartyRepository;
    private final AddressService addressService;
    private final CasePartyRepresentativeService casePartyRepresentativeService;
    private final SecurityContextService securityContextService;

    @Transactional
    public CasePartyEntity createApplicantCaseParty(PTCaseEntity ptCaseEntity, PTCase ptCase, UUID idamId) {
        CasePartyEntity caseParty = CasePartyEntity.builder()
            .firstName(ptCase.getApplicantFirstName())
            .lastName(ptCase.getApplicantLastName())
            .emailAddress(ptCase.getEmail())
            .ptCase(ptCaseEntity)
            .casePartyRole(APPLICANT)
            .idamId(idamId)
            .build();
        casePartyRepository.save(caseParty);

        PartyDetails partyDetails = PartyDetails.builder()
            .postcode(ptCase.getPostcode())
            .build();
        addressService.updatePropertyAddress(partyDetails, caseParty, ptCaseEntity);

        return caseParty;
    }

    @Transactional
    public void updateWithLandlordDetails(PTCaseEntity ptCaseEntity, LandlordDetails landlordDetails) {
        PartyDetails landlord = landlordDetails.getLandlord();
        if (landlord == null) {
            return;
        }
        CasePartyEntity landlordPartyEntity = updatePartyDetails(ptCaseEntity, landlord, LANDLORD);
        setIfNotNull(landlordDetails.getHasRepresentative(), landlordPartyEntity::setHasRepresentative);
        casePartyRepository.save(landlordPartyEntity);

        PartyDetails representative = landlordDetails.getRepresentative();
        switch (landlordDetails.getHasRepresentative()) {
            case YES ->
                casePartyRepresentativeService.updateRepresentativeForLandlord(landlordPartyEntity, representative);
            case NO, NOT_SURE ->
                casePartyRepresentativeService.removeRepresentativeForParty(
                    landlordPartyEntity, LANDLORD_REPRESENTATIVE);
            case null -> { }
        }
    }

    @Transactional
    public CasePartyEntity updatePartyDetails(PTCaseEntity ptCaseEntity, PartyDetails partyDetails, PartyRole role) {
        if (partyDetails == null) {
            return null;
        }

        CasePartyEntity caseParty = getPartyForCaseByRole(ptCaseEntity, role)
            .orElse(new CasePartyEntity());
        caseParty.setPtCase(ptCaseEntity);
        caseParty.setCasePartyRole(role);
        setIfNotNull(partyDetails.getFirstName(), caseParty::setFirstName);
        setIfNotNull(partyDetails.getLastName(), caseParty::setLastName);
        setIfNotNull(partyDetails.getEmailAddress(), caseParty::setEmailAddress);
        setIfNotNull(partyDetails.getPhoneNumber(), caseParty::setPhoneNumberForCalls);
        setIfNotNull(partyDetails.getOrganisationName(), caseParty::setOrganisationName);
        caseParty = casePartyRepository.save(caseParty);

        addressService.updatePartyAddress(partyDetails, caseParty);

        return caseParty;
    }

    @Transactional
    public void updateLandlordWithLandlordResponse(LandlordResponse landlordResponse, CasePartyEntity landlord) {
        AddressDetails landlordAddressDetails = landlordResponse.getLandlordAddress();
        if (landlordAddressDetails != null) {
            addressService.updatePartyAddress(landlordAddressDetails, landlord);
        }

        setIfNotNull(landlordResponse.getLandlordPhoneNumber(), landlord::setPhoneNumberForCalls);
        casePartyRepository.save(landlord);
    }

    @Transactional
    public void removeParty(CasePartyEntity casePartyEntity) {
        casePartyRepository.delete(casePartyEntity);
    }

    public Optional<CasePartyEntity> getPartyForCaseByRole(PTCaseEntity ptCaseEntity, PartyRole roleName) {
        return ptCaseEntity.getParties().stream()
            .filter(caseParty -> caseParty.getCasePartyRole() == roleName)
            .findFirst();
    }

    public Optional<CasePartyEntity> getPartyForCurrentUser(PTCaseEntity ptCaseEntity) {
        UUID idamId = securityContextService.findCurrentUserIdamId();

        return ptCaseEntity.getParties().stream()
            .filter(caseParty -> idamId.equals(caseParty.getIdamId()))
            .findFirst();
    }
}
