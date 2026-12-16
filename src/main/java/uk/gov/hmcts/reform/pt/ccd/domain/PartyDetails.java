package uk.gov.hmcts.reform.pt.ccd.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.SuperBuilder;
import lombok.ToString;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.CitizenAccess;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PartyDetails extends AddressDetails {
    @CCD(
        label = "First name",
        access = {CitizenAccess.class}
    )
    private String firstName;

    @CCD(
        label = "Last name",
        access = {CitizenAccess.class}
    )
    private String lastName;

    @CCD(
        label = "Organisation name",
        access = {CitizenAccess.class}
    )
    private String organisationName;

    @CCD(
        label = "Email address",
        access = {CitizenAccess.class}
    )
    private String emailAddress;

    @CCD(
        label = "Phone number",
        access = {CitizenAccess.class}
    )
    private String phoneNumber;

    @CCD(
        label = "Party's dx number",
        access = {CitizenAccess.class}
    )
    private String dxNumber;

    @CCD(
        label = "Party's PCQ ID"
    )
    private String pcqId;
}
