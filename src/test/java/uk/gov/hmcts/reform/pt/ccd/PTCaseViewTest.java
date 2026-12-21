package uk.gov.hmcts.reform.pt.ccd;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.CaseViewRequest;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;
import uk.gov.hmcts.reform.pt.ccd.domain.PartyRole;
import uk.gov.hmcts.reform.pt.ccd.domain.State;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.CasePropertyAddressEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.service.CasePartyService;
import uk.gov.hmcts.reform.pt.service.PTCaseService;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PTCaseViewTest {

    private static final long CASE_REF = 1234567890123456L;

    @Mock
    private PTCaseService ptCaseService;

    @Mock
    private CasePartyService casePartyService;

    @InjectMocks
    private PTCaseView ptCaseView;

    @Test
    void shouldMapApplicantLandlordAndPropertyAddress() {
        CasePartyEntity applicant = applicant();
        CasePartyEntity landlord = party("John", "Smith");

        PTCase result = getCase(Optional.of(applicant), Optional.of(landlord), address());

        assertThat(result.getApplicantFirstName()).isEqualTo("Jane");
        assertThat(result.getApplicantLastName()).isEqualTo("Doe");
        assertThat(result.getFormattedPropertyAddress())
            .isEqualTo("10 Downing Street, Westminster, London, Greater London, SW1A 2AA");
        assertThat(result.getFormattedCaseName()).isEqualTo("Jane Doe vs John Smith");
        assertThat(result.getCaseHeaderMarkdown())
            .contains(">Case Number: 1234-5678-9012-3456</p>")
            .contains(">10 Downing Street, Westminster, London, Greater London, SW1A 2AA</p>")
            .contains(">Jane Doe vs John Smith</p>");
        assertThat(result.getPropertyDetails())
            .satisfies(address -> {
                assertThat(address.getAddressLine1()).isEqualTo("10 Downing Street");
                assertThat(address.getAddressLine2()).isEqualTo("Westminster");
                assertThat(address.getPostTown()).isEqualTo("London");
                assertThat(address.getCounty()).isEqualTo("Greater London");
                assertThat(address.getPostcode()).isEqualTo("SW1A 2AA");
            });
        assertLandlord(result);
    }

    @Test
    void shouldMapApplicantWithoutAddresses() {
        PTCase result = getCase(Optional.of(applicant()), Optional.of(party("John", "Smith")), null);

        assertThat(result.getApplicantFirstName()).isEqualTo("Jane");
        assertThat(result.getApplicantLastName()).isEqualTo("Doe");
        assertThat(result.getFormattedPropertyAddress()).isNull();
        assertThat(result.getFormattedCaseName()).isEqualTo("Jane Doe vs John Smith");
        assertThat(result.getPropertyDetails()).isNull();
        assertLandlord(result);
    }

    @Test
    void shouldMapCaseWithoutApplicant() {
        PTCase result = getCase(Optional.empty(), Optional.of(party("John", "Smith")), null);

        assertThat(result.getApplicantFirstName()).isNull();
        assertThat(result.getApplicantLastName()).isNull();
        assertThat(result.getFormattedPropertyAddress()).isNull();
        assertThat(result.getFormattedCaseName()).isEmpty();
        assertThat(result.getPropertyDetails()).isNull();
        assertLandlord(result);
    }

    @Test
    void shouldMapCaseWithoutLandlord() {
        PTCase result = getCase(Optional.of(applicant()), Optional.empty(), address());

        assertThat(result.getApplicantFirstName()).isEqualTo("Jane");
        assertThat(result.getApplicantLastName()).isEqualTo("Doe");
        assertThat(result.getFormattedPropertyAddress())
            .isEqualTo("10 Downing Street, Westminster, London, Greater London, SW1A 2AA");
        assertThat(result.getFormattedCaseName()).isEmpty();
        assertThat(result.getLandlordDetails()).isNull();
        assertThat(result.getPropertyDetails())
            .satisfies(address -> {
                assertThat(address.getAddressLine1()).isEqualTo("10 Downing Street");
                assertThat(address.getAddressLine2()).isEqualTo("Westminster");
                assertThat(address.getPostTown()).isEqualTo("London");
                assertThat(address.getCounty()).isEqualTo("Greater London");
                assertThat(address.getPostcode()).isEqualTo("SW1A 2AA");
            });
    }

    @Test
    void shouldMapCaseWithoutApplicantOrLandlord() {
        var result = getCase(Optional.empty(), Optional.empty(), null);

        assertThat(result.getApplicantFirstName()).isNull();
        assertThat(result.getApplicantLastName()).isNull();
        assertThat(result.getFormattedPropertyAddress()).isNull();
        assertThat(result.getFormattedCaseName()).isEmpty();
        assertThat(result.getLandlordDetails()).isNull();
        assertThat(result.getPropertyDetails()).isNull();
    }

    @SuppressWarnings("unchecked")
    private PTCase getCase(
        Optional<CasePartyEntity> applicant,
        Optional<CasePartyEntity> landlord,
        CasePropertyAddressEntity propertyAddress
    ) {
        CaseViewRequest<State> request = mock(CaseViewRequest.class);
        when(request.caseRef()).thenReturn(CASE_REF);

        var entity = PTCaseEntity.builder()
            .caseReference(CASE_REF)
            .propertyAddress(propertyAddress)
            .build();

        when(ptCaseService.getCase(CASE_REF)).thenReturn(entity);
        when(casePartyService.getPartyForCaseByRole(entity, PartyRole.APPLICANT))
            .thenReturn(applicant);
        when(casePartyService.getPartyForCaseByRole(entity, PartyRole.LANDLORD))
            .thenReturn(landlord);

        return ptCaseView.getCase(request);
    }

    private static CasePartyEntity applicant() {
        return CasePartyEntity.builder()
            .firstName("Jane")
            .lastName("Doe")
            .build();
    }

    private static CasePartyEntity party(String firstName, String lastName) {
        return CasePartyEntity.builder()
            .firstName(firstName)
            .lastName(lastName)
            .build();
    }

    private static CasePropertyAddressEntity address() {
        return CasePropertyAddressEntity.builder()
            .addressLine1("10 Downing Street")
            .addressLine2("Westminster")
            .townCity("London")
            .county("Greater London")
            .postcode("SW1A 2AA")
            .build();
    }

    private static void assertLandlord(PTCase result) {
        assertThat(result.getLandlordDetails()).isNotNull();
        assertThat(result.getLandlordDetails().getLandlord())
            .satisfies(party -> {
                assertThat(party.getFirstName()).isEqualTo("John");
                assertThat(party.getLastName()).isEqualTo("Smith");
            });
    }
}
