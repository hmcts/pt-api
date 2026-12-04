package uk.gov.hmcts.reform.pt.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordRepresentativeType;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyRole;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.repository.CasePartyRepository;
import uk.gov.hmcts.reform.pt.security.SecurityContextService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CasePartyServiceTest {

    @Mock
    private CasePartyRepository casePartyRepository;

    @Mock
    private AddressService addressService;

    @Mock
    private SecurityContextService securityContextService;

    @InjectMocks
    private CasePartyService casePartyService;

    @Test
    @DisplayName("Should create CasePartyEntity and related entities")
    void createApplicantCaseParty() {
        PTCase ptCase = PTCase.builder()
            .applicantFirstName("John")
            .applicantLastName("Doe")
            .email("john.doe@example.com")
            .postcode("AB12 3CD")
            .build();
        UUID idamId = UUID.randomUUID();
        long caseReference = 1234L;
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(caseReference).build();

        CasePartyEntity result = casePartyService.createApplicantCaseParty(ptCaseEntity, ptCase, idamId);

        assertThat(result.getFirstName()).isEqualTo("John");
        assertThat(result.getLastName()).isEqualTo("Doe");
        assertThat(result.getEmailAddress()).isEqualTo("john.doe@example.com");
        assertThat(result.getPtCase().getCaseReference()).isEqualTo(caseReference);
        assertThat(result.getCasePartyRole()).isEqualTo(PartyRole.APPLICANT);
        assertThat(result.getIdamId()).isEqualTo(idamId);

        verify(casePartyRepository).save(any(CasePartyEntity.class));
        verify(addressService).updatePropertyAddress(any(PartyDetails.class), eq(result), eq(ptCaseEntity));
    }

    @Test
    @DisplayName("Should do nothing when landlord party details is null")
    void updateWithLandlordDetailsWhenLandlordNull() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();
        LandlordDetails landlordDetails = LandlordDetails.builder().build();

        casePartyService.updateWithLandlordDetails(ptCaseEntity, landlordDetails);

        verify(casePartyRepository, never()).save(any());
        verify(addressService, never()).updatePartyAddress(any(), any());
    }

    @Test
    @DisplayName("Should update landlord and letting agent when representative type is LETTING_AGENT")
    void updateWithLandlordDetailsLettingAgent() {
        CasePartyEntity existingRep = CasePartyEntity.builder()
            .casePartyRole(PartyRole.LANDLORD_REPRESENTATIVE).build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .parties(new ArrayList<>(List.of(existingRep)))
            .build();

        PartyDetails landlordParty = PartyDetails.builder().firstName("Landlord").build();
        PartyDetails lettingAgentParty = PartyDetails.builder().firstName("Agent").build();
        LandlordDetails landlordDetails = LandlordDetails.builder()
            .landlordPartyDetails(landlordParty)
            .lettingAgentPartyDetails(lettingAgentParty)
            .representativeType(LandlordRepresentativeType.LETTING_AGENT)
            .build();

        casePartyService.updateWithLandlordDetails(ptCaseEntity, landlordDetails);

        verify(casePartyRepository).delete(existingRep);
        verify(casePartyRepository, times(2)).save(any(CasePartyEntity.class));
    }

    @Test
    @DisplayName("Should update landlord and representative when representative type is REPRESENTATIVE")
    void updateWithLandlordDetailsRepresentative() {
        CasePartyEntity existingLandlord = CasePartyEntity.builder().casePartyRole(PartyRole.LANDLORD).build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .parties(new ArrayList<>(List.of(existingLandlord)))
            .build();

        PartyDetails landlordParty = PartyDetails.builder().firstName("Landlord").build();
        PartyDetails repParty = PartyDetails.builder().firstName("Rep").build();
        LandlordDetails landlordDetails = LandlordDetails.builder()
            .landlordPartyDetails(landlordParty)
            .representativePartyDetails(repParty)
            .representativeType(LandlordRepresentativeType.REPRESENTATIVE)
            .build();

        casePartyService.updateWithLandlordDetails(ptCaseEntity, landlordDetails);

        verify(casePartyRepository).delete(existingLandlord);
    }

    @Test
    @DisplayName("Should update both when representative type is LETTING_AGENT_AND_REPRESENTATIVE")
    void updateWithLandlordDetailsBoth() {

        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().parties(new ArrayList<>()).build();
        PartyDetails landlordParty = PartyDetails.builder().firstName("Landlord").build();
        PartyDetails agentParty = PartyDetails.builder().firstName("Agent").build();
        PartyDetails repParty = PartyDetails.builder().firstName("Rep").build();
        LandlordDetails landlordDetails = LandlordDetails.builder()
            .landlordPartyDetails(landlordParty)
            .lettingAgentPartyDetails(agentParty)
            .representativePartyDetails(repParty)
            .representativeType(LandlordRepresentativeType.LETTING_AGENT_AND_REPRESENTATIVE)
            .build();

        casePartyService.updateWithLandlordDetails(ptCaseEntity, landlordDetails);

        verify(casePartyRepository, times(3)).save(any(CasePartyEntity.class));
    }

    @Test
    @DisplayName("Should remove agent and rep when representative type is NO_LETTING_AGENT_OR_REPRESENTATIVE")
    void updateWithLandlordDetailsNone() {
        CasePartyEntity existingAgent = CasePartyEntity.builder().casePartyRole(PartyRole.LETTING_AGENT).build();
        CasePartyEntity existingRep = CasePartyEntity.builder()
            .casePartyRole(PartyRole.LANDLORD_REPRESENTATIVE).build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .parties(new ArrayList<>(List.of(existingAgent, existingRep)))
            .build();

        PartyDetails landlordParty = PartyDetails.builder().firstName("Landlord").build();
        LandlordDetails landlordDetails = LandlordDetails.builder()
            .landlordPartyDetails(landlordParty)
            .representativeType(LandlordRepresentativeType.NO_LETTING_AGENT_OR_REPRESENTATIVE)
            .build();

        casePartyService.updateWithLandlordDetails(ptCaseEntity, landlordDetails);

        verify(casePartyRepository).delete(existingAgent);
        verify(casePartyRepository).delete(existingRep);
    }

    @Test
    @DisplayName("Should remove agent and rep when representative type is NOT_SURE")
    void updateWithLandlordDetailsNotSure() {
        CasePartyEntity existingAgent = CasePartyEntity.builder().casePartyRole(PartyRole.LETTING_AGENT).build();
        CasePartyEntity existingRep = CasePartyEntity.builder()
            .casePartyRole(PartyRole.LANDLORD_REPRESENTATIVE).build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .parties(new ArrayList<>(List.of(existingAgent, existingRep)))
            .build();

        PartyDetails landlordParty = PartyDetails.builder().firstName("Landlord").build();
        LandlordDetails landlordDetails = LandlordDetails.builder()
            .landlordPartyDetails(landlordParty)
            .representativeType(LandlordRepresentativeType.NOT_SURE)
            .build();

        casePartyService.updateWithLandlordDetails(ptCaseEntity, landlordDetails);

        verify(casePartyRepository).delete(existingAgent);
        verify(casePartyRepository).delete(existingRep);
    }

    @Test
    @DisplayName("Should do nothing when partyDetails is null in updatePartyDetails")
    void updatePartyDetailsWhenNull() {
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().build();

        casePartyService.updatePartyDetails(ptCaseEntity, null, PartyRole.LANDLORD);

        verify(casePartyRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should update existing party details when party exists for role")
    void updatePartyDetailsWhenPartyExists() {
        CasePartyEntity existing = CasePartyEntity.builder().casePartyRole(PartyRole.LANDLORD).build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder()
            .parties(List.of(existing))
            .build();

        PartyDetails partyDetails = PartyDetails.builder()
            .firstName("Jane")
            .lastName("Smith")
            .emailAddress("jane@example.com")
            .phoneNumber("123456")
            .organisationName("Org")
            .dxNumber("DX123")
            .build();

        casePartyService.updatePartyDetails(ptCaseEntity, partyDetails, PartyRole.LANDLORD);

        assertThat(existing.getFirstName()).isEqualTo("Jane");
        assertThat(existing.getLastName()).isEqualTo("Smith");
        assertThat(existing.getEmailAddress()).isEqualTo("jane@example.com");
        assertThat(existing.getPhoneNumber()).isEqualTo("123456");
        assertThat(existing.getOrganisationName()).isEqualTo("Org");
        assertThat(existing.getReferenceNumberForCommunications()).isEqualTo("DX123");
        verify(casePartyRepository).save(existing);
        verify(addressService).updatePartyAddress(partyDetails, existing);
        verify(addressService, never()).updatePropertyAddress(any(), any(), any());
    }

    @Test
    @DisplayName("Should remove the party, which also removes its address")
    void removeParty() {
        CasePartyEntity party = CasePartyEntity.builder().build();

        casePartyService.removeParty(party);

        verify(casePartyRepository).delete(party);
    }

    @Test
    @DisplayName("Should return party when matching role exists")
    void getPartyForCaseByRoleFound() {
        CasePartyEntity party = CasePartyEntity.builder().casePartyRole(PartyRole.APPLICANT).build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().parties(List.of(party)).build();

        Optional<CasePartyEntity> result = casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.APPLICANT);

        assertThat(result).contains(party);
    }

    @Test
    @DisplayName("Should return empty when matching role not found")
    void getPartyForCaseByRoleNotFound() {
        CasePartyEntity party = CasePartyEntity.builder().casePartyRole(PartyRole.LANDLORD).build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().parties(List.of(party)).build();

        Optional<CasePartyEntity> result = casePartyService.getPartyForCaseByRole(ptCaseEntity, PartyRole.APPLICANT);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should return party matching the current user's IDAM id")
    void getPartyForCurrentUserFound() {
        UUID idamId = UUID.randomUUID();
        CasePartyEntity applicant = CasePartyEntity.builder()
            .casePartyRole(PartyRole.APPLICANT)
            .idamId(UUID.randomUUID())
            .build();
        CasePartyEntity landlord = CasePartyEntity.builder()
            .casePartyRole(PartyRole.LANDLORD)
            .idamId(idamId)
            .build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().parties(List.of(applicant, landlord)).build();

        when(securityContextService.findCurrentUserIdamId()).thenReturn(Optional.of(idamId));

        Optional<CasePartyEntity> result = casePartyService.getPartyForCurrentUser(ptCaseEntity);

        assertThat(result).contains(landlord);
    }

    @Test
    @DisplayName("Should return empty when no party on the case is linked to the current user")
    void getPartyForCurrentUserNoMatchingParty() {
        CasePartyEntity unlinkedParty = CasePartyEntity.builder()
            .casePartyRole(PartyRole.LANDLORD)
            .build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().parties(List.of(unlinkedParty)).build();

        when(securityContextService.findCurrentUserIdamId()).thenReturn(Optional.of(UUID.randomUUID()));

        Optional<CasePartyEntity> result = casePartyService.getPartyForCurrentUser(ptCaseEntity);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should return empty when there is no security context on the current thread")
    void getPartyForCurrentUserNoSecurityContext() {
        CasePartyEntity applicant = CasePartyEntity.builder()
            .casePartyRole(PartyRole.APPLICANT)
            .idamId(UUID.randomUUID())
            .build();
        PTCaseEntity ptCaseEntity = PTCaseEntity.builder().parties(List.of(applicant)).build();

        when(securityContextService.findCurrentUserIdamId()).thenReturn(Optional.empty());

        Optional<CasePartyEntity> result = casePartyService.getPartyForCurrentUser(ptCaseEntity);

        assertThat(result).isEmpty();
    }
}
