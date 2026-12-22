package uk.gov.hmcts.reform.pt.ccd.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.SuperBuilder;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.CitizenAccess;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class AddressDetails {
    @CCD(
        label = "Address line 1",
        access = {CitizenAccess.class},
        max = 100
    )
    private String addressLine1;

    @CCD(
        label = "Address line 2",
        access = {CitizenAccess.class},
        max = 100
    )
    private String addressLine2;

    @CCD(
        label = "Post town",
        access = {CitizenAccess.class},
        max = 100
    )
    private String postTown;

    @CCD(
        label = "County",
        access = {CitizenAccess.class},
        max = 100
    )
    private String county;

    @CCD(
        label = "Postcode",
        access = {CitizenAccess.class},
        max = 16
    )
    private String postcode;

    @CCD(
        label = "Country",
        access = {CitizenAccess.class},
        max = 100
    )
    private String country;
}
