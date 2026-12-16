package uk.gov.hmcts.reform.pt.ccd.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.CitizenAccess;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandlordResponsePropertyAddress {

    @CCD(
        label = "Tenant provided correct address",
        access = {CitizenAccess.class}
    )
    private YesOrNo tenantProvidedCorrectAddress;

    @CCD(
        label = "Address line 1",
        access = {CitizenAccess.class}
    )
    private String addressLine1;

    @CCD(
        label = "Address line 2",
        access = {CitizenAccess.class}
    )
    private String addressLine2;

    @CCD(
        label = "Post Town",
        access = {CitizenAccess.class}
    )
    private String postTown;

    @CCD(
        label = "County",
        access = {CitizenAccess.class}
    )
    private String county;

    @CCD(
        label = "Postcode",
        access = {CitizenAccess.class}
    )
    private String postCode;
}
