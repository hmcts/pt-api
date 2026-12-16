package uk.gov.hmcts.reform.pt.dto;

import lombok.Builder;
import lombok.Data;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;

import java.util.UUID;

@Data
@Builder
public class PartyDto {
    private String firstName;
    private String lastName;
    private String organisationName;
    private String emailAddress;
    private String phoneNumber;
    private UUID pcqId;

    private String addressLine1;
    private String addressLine2;
    private String postTown;
    private String county;
    private String postcode;
    private String country;

    private String landlordIndividualOrOrganisation;
    private String landlordEmailAddress;
    private String landlordAddressLine1;
    private String landlordAddressLine2;
    private String landlordPostTown;
    private String landlordCounty;
    private String landlordPostcode;
    private String landlordCountry;
    private String landlordPhoneNumber;
    private String landlordHasRepresentative;
    private String representativeFirstName;
    private String representativeLastName;
    private String representativeCompanyName;
    private String representativeAddressLine1;
    private String representativeAddressLine2;
    private String representativePostTown;
    private String representativeCounty;
    private String representativePostcode;
    private String representativeEmailAddress;
    private String representativePhoneNumber;
}
