package uk.gov.hmcts.reform.pt.ccd.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.CitizenAccess;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandlordResponse {
    @CCD(
        label = "Responding to the tenant's answers about tenancy details",
        access = {CitizenAccess.class}
    )
    private YesOrNo respondToTenantAnswersAboutTenancyDetails;

    @CCD(
        label = "Response to the tenant's answers about tenancy details",
        access = {CitizenAccess.class}
    )
    private String respondToTenantAnswersAboutTenancyDetailsDescription;

    @CCD(
        label = "Responding to the tenant's answers about property details",
        access = {CitizenAccess.class}
    )
    private YesOrNo respondToTenantAnswersAboutPropertyDetails;

    @CCD(
        label = "Response to the tenant's answers about property details",
        access = {CitizenAccess.class}
    )
    private String respondToTenantAnswersAboutPropertyDetailsDescription;

    @CCD(
        label = "Agrees with the rent proposed by the tenant",
        access = {CitizenAccess.class}
    )
    private YesOrNo agreeWithRentProposedByTenant;

    @CCD(
        label = "Landlord's proposed rent and reasons",
        access = {CitizenAccess.class}
    )
    private String landlordProposedRentAmountAndReasons;

    @CCD(
        label = "Responding to the tribunal about the tenant's answers about experiencing hardship",
        access = {CitizenAccess.class}
    )
    private YesOrNo respondToTribunalAboutTenantExperiencingHardshipAnswers;

    @CCD(
        label = "Response to the tenant's answers about experiencing hardship",
        access = {CitizenAccess.class}
    )
    private String tenantsAnswersExperiencingHardshipResponse;

    @CCD(
        label = "Agrees to a decision without a hearing",
        access = {CitizenAccess.class}
    )
    private YesOrNo decisionWithoutHearing;

    @CCD(
        label = "Reason a decision cannot be made without a hearing",
        access = {CitizenAccess.class}
    )
    private String decisionWithoutHearingReason;

    @CCD(
        label = "Landlord's address is correct",
        access = {CitizenAccess.class}
    )
    private YesOrNo landlordAddressCorrect;

    @CCD(
        label = "Landlord's address",
        access = {CitizenAccess.class}
    )
    private AddressDetails landlordAddress;

    @CCD(
        label = "Landlord phone number",
        access = {CitizenAccess.class}
    )
    private String landlordPhoneNumber;

    @CCD(
        label = "Does the landlord need extra support during the case?",
        access = {CitizenAccess.class}
    )
    private YesOrNo extraSupportRequired;

    @CCD(
        label = "Extra support the landlord needs",
        access = {CitizenAccess.class}
    )
    private String extraSupportRequiredDetails;

    @CCD(
        label = "Evidence supporting response to tenancy details",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> tenancyDetailsResponseEvidence = new ArrayList<>();

    @CCD(
        label = "Evidence supporting response to property details",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> propertyDetailsResponseEvidence = new ArrayList<>();

    @CCD(
        label = "Evidence supporting response to proposed rent",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> proposedRentResponseEvidence = new ArrayList<>();
}
