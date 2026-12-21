package uk.gov.hmcts.reform.pt.ccd.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.CitizenAccess;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentDetails {
    @CCD(
        label = "Tribunal previously determined tenancy rent",
        access = {CitizenAccess.class}
    )
    private YesOrNo tribunalPreviouslyDeterminedTenancyRent;

    @CCD(
        label = "Previous tribunal case reference",
        access = {CitizenAccess.class},
        max = 30
    )
    private String previousTribunalCaseReference;

    @CCD(
        label = "Rent payment frequency",
        access = {CitizenAccess.class}
    )
    private Frequency rentPaymentFrequency;

    @CCD(
        label = "Weekly rent cost",
        access = {CitizenAccess.class}
    )
    private Double rentCostWeekly;

    @CCD(
        label = "Rent cost fortnightly",
        access = {CitizenAccess.class}
    )
    private Double rentCostFortnightly;

    @CCD(
        label = "Rent cost monthly",
        access = {CitizenAccess.class}
    )
    private Double rentCostMonthly;

    @CCD(
        label = "Rent cost yearly",
        access = {CitizenAccess.class}
    )
    private Double rentCostYearly;

    @CCD(
        label = "Rent includes council tax",
        access = {CitizenAccess.class}
    )
    private YesOrNo rentIncludesCouncilTax;

    @CCD(
        label = "Council tax frequency",
        access = {CitizenAccess.class}
    )
    private Frequency councilTaxFrequency;

    @CCD(
        label = "Weekly council tax cost",
        access = {CitizenAccess.class}
    )
    private Double councilTaxCostWeekly;

    @CCD(
        label = "Fortnightly council tax cost",
        access = {CitizenAccess.class}
    )
    private Double councilTaxCostFortnightly;

    @CCD(
        label = "Monthly council tax cost",
        access = {CitizenAccess.class}
    )
    private Double councilTaxCostMonthly;

    @CCD(
        label = "Yearly council tax cost",
        access = {CitizenAccess.class}
    )
    private Double councilTaxCostYearly;

    @CCD(
        label = "Council tax frequency and cost details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String councilTaxFrequencyAndCostDetails;

    @CCD(
        label = "Utilities paid frequency",
        access = {CitizenAccess.class}
    )
    private Frequency utilitiesPaidFrequency;

    @CCD(
        label = "Weekly utilities cost",
        access = {CitizenAccess.class}
    )
    private Double utilitiesPaidCostWeekly;

    @CCD(
        label = "Fortnightly utilities cost",
        access = {CitizenAccess.class}
    )
    private Double utilitiesPaidCostFortnightly;

    @CCD(
        label = "Monthly utilities cost",
        access = {CitizenAccess.class}
    )
    private Double utilitiesPaidCostMonthly;

    @CCD(
        label = "Yearly utilities cost",
        access = {CitizenAccess.class}
    )
    private Double utilitiesPaidCostYearly;

    @CCD(
        label = "Utilities paid frequency and cost details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String utilitiesPaidFrequencyAndCostDetails;

    @CCD(
        label = "Does rent include utility charges",
        access = {CitizenAccess.class}
    )
    private YesOrNo rentInclusiveOfUtilityCharges;

    @CCD(
        label = "Current tenancy start date",
        access = {CitizenAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate currentTenancyStartDate;

    @CCD(
        label = "Current tenancy end date",
        access = {CitizenAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate currentTenancyEndDate;

    @CCD(
        label = "Does current tenancy replace original tenancy",
        access = {CitizenAccess.class}
    )
    private YesNoNotSure currentTenancyReplaceOriginalTenancy;

    @CCD(
        label = "Original tenancy start date",
        access = {CitizenAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate originalTenancyStartDate;

    @CCD(
        label = "Additional charges vary",
        access = {CitizenAccess.class}
    )
    private YesOrNo additionalRentalServiceChargesVary;

    @CCD(
        label = "Additional charges vary details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String varyingAdditionalRentalServiceChargesDetails;

    @CCD(
        label = "Any other charges",
        access = {CitizenAccess.class}
    )
    private YesOrNo anyOtherHouseholdManagementCharges;

    @CCD(
        label = "Other charges details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String otherHouseholdManagementChargesDetails;

    @CCD(
        label = "Applicant's suggested market rent",
        access = {CitizenAccess.class}
    )
    private Double applicantSuggestedMarketRent;

    @CCD(
        label = "Applicant's suggested market rent frequency",
        access = {CitizenAccess.class}
    )
    private Frequency applicantSuggestedMarketRentFrequency;

    @CCD(
        label = "Applicant's suggested market rent frequency other details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String applicantSuggestedMarketRentFrequencyOther;

    @CCD(
        label = "Applicant's suggested market rent reasons",
        access = {CitizenAccess.class},
        max = 500
    )
    private String applicantSuggestedMarketRentReasons;

    @CCD(
        label = "Evidence supporting proposed rent",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> suggestedMarketRentEvidence = new ArrayList<>();

    @CCD(
        label = "Have any additional property information to consider when determining rent",
        access = {CitizenAccess.class}
    )
    private YesOrNo additionalInfoToConsiderWhenDeterminingRent;

    @CCD(
        label = "Additional property information to consider when determining rent details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String additionalInfoToConsiderWhenDeterminingRentDetails;
}
