package uk.gov.hmcts.reform.pt.ccd;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;
import uk.gov.hmcts.reform.pt.ccd.domain.State;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole;

import static java.lang.System.getenv;
import static java.util.Optional.ofNullable;
import static uk.gov.hmcts.reform.pt.ccd.common.CcdConstants.NEVER_SHOW;
import static uk.gov.hmcts.reform.pt.ccd.domain.State.AWAITING_SUBMISSION_TO_HMCTS;

/**
 * Setup some common PT case type configuration.
 */
@Component
public class CaseType implements CCDConfig<PTCase, State, UserRole> {

    private static final String CASE_TYPE_ID = "PT";
    private static final String CASE_TYPE_NAME = "Property Tribunal";
    private static final String CASE_TYPE_DESCRIPTION = "Property Tribunal Case Type";
    private static final String JURISDICTION_ID = "PT";
    private static final String JURISDICTION_NAME = "Property Tribunal";
    private static final String JURISDICTION_DESCRIPTION = "Property Tribunal Jurisdiction";

    @Value("${hmcts.hmctsOrgId}")
    private String hmctsServiceId;

    @Value("${caseApi.url}")
    private String caseApiUrl;

    public static String getCaseType() {
        return withSuffix(CASE_TYPE_ID, "-");
    }

    public static String getCaseTypeName() {
        return withSuffix(CASE_TYPE_NAME, " ");
    }

    public static String getJurisdictionId() {
        return JURISDICTION_ID;
    }

    private static String withSuffix(String base, String separator) {
        return ofNullable(getenv().get("CASE_TYPE_SUFFIX"))
            .map(changeId -> base + separator + changeId)
            .orElse(base);
    }

    private static String stateNotEquals(State state) {
        return "[STATE]!=\"%s\"".formatted(state.name());
    }

    @Override
    public void configure(final ConfigBuilder<PTCase, State, UserRole> builder) {
        builder.setCallbackHost(caseApiUrl);

        builder.caseType(getCaseType(), getCaseTypeName(), CASE_TYPE_DESCRIPTION);
        builder.jurisdiction(JURISDICTION_ID, JURISDICTION_NAME, JURISDICTION_DESCRIPTION);
        builder.hmctsServiceId(hmctsServiceId);

        final String label = "Applicant First Name";
        builder.searchInputFields()
            .field(PTCase::getApplicantFirstName, label);
        builder.searchCasesFields()
            .field(PTCase::getApplicantFirstName, label);

        builder.searchResultFields()
            .field(PTCase::getApplicantFirstName, label);
        builder.workBasketInputFields()
            .field(PTCase::getApplicantFirstName, label);
        builder.workBasketResultFields()
            .field(PTCase::getApplicantFirstName, label);

        builder.tab("Example", "Example Tab")
            .field(PTCase::getFormattedPropertyAddress, NEVER_SHOW)
            .field(PTCase::getFormattedCaseName, NEVER_SHOW)
            .field(PTCase::getCaseHeader)
            .field(PTCase::getApplicantFirstName);
        builder.tab("serviceRequest", "Service Request")
            .showCondition(stateNotEquals(AWAITING_SUBMISSION_TO_HMCTS))
            .field(PTCase::getFormattedPropertyAddress, NEVER_SHOW)
            .field(PTCase::getFormattedCaseName, NEVER_SHOW)
            .field(PTCase::getCaseHeader)
            .field("waysToPay");
        builder.tab("paymentHistory", "Payment History")
            .showCondition(stateNotEquals(AWAITING_SUBMISSION_TO_HMCTS))
            .field(PTCase::getFormattedPropertyAddress, NEVER_SHOW)
            .field(PTCase::getFormattedCaseName, NEVER_SHOW)
            .field(PTCase::getCaseHeader)
            .field(PTCase::getCasePaymentHistoryViewer);
    }
}
