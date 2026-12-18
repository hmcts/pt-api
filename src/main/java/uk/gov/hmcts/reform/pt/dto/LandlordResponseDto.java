package uk.gov.hmcts.reform.pt.dto;

import lombok.Builder;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;

import java.util.List;

@Getter
@Builder
public class LandlordResponseDto {
    private YesOrNo respondToTenantAnswersAboutTenancyDetails;
    private String respondToTenantAnswersAboutTenancyDetailsDescription;
    private YesOrNo respondToTenantAnswersAboutPropertyDetails;
    private String respondToTenantAnswersAboutPropertyDetailsDescription;
    private YesOrNo agreeWithRentProposedByTenant;
    private String landlordProposedRentAmountAndReasons;
    private YesOrNo respondToTribunalAboutTenantExperiencingHardshipAnswers;
    private String tenantsAnswersExperiencingHardshipResponse;
    private YesOrNo decisionWithoutHearing;
    private String decisionWithoutHearingReason;
    private YesOrNo landlordAddressCorrect;
    private String landlordPhoneNumber;
    private YesOrNo extraSupportRequired;
    private String extraSupportRequiredDetails;
    private List<DocumentDto> tenancyDetailsResponseEvidence;
    private List<DocumentDto> propertyDetailsResponseEvidence;
    private List<DocumentDto> proposedRentResponseEvidence;
}
