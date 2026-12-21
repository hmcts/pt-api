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
public class HelpWithFeesDetails {

    @CCD(
        label = "Does the applicant need help with fees?",
        access = {CitizenAccess.class}
    )
    private YesOrNo needHelpWithFees;

    @CCD(
        label = "Has the applicant applied for help with fees?",
        access = {CitizenAccess.class}
    )
    private YesOrNo appliedForHelpWithFees;

    @CCD(
        label = "Help with fees reference number",
        access = {CitizenAccess.class},
        max = 32
    )
    private String referenceNumber;
}
