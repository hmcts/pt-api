package uk.gov.hmcts.reform.pt.ccd.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.FieldType;
import uk.gov.hmcts.ccd.sdk.type.TTL;
import uk.gov.hmcts.ccd.sdk.type.WaysToPay;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.CaseworkerAccess;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.CitizenAccess;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.PaymentTabAccess;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.SystemUserAccess;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.SuperUserAccess;

import java.util.Set;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.CasePaymentHistoryViewer;
import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedList;

@Builder
@Data
public class PTCase {
    @CCD(
        label = "Applicant's first name",
        access = {CitizenAccess.class}
    )
    private String applicantFirstName;

    @CCD(
        label = "Applicant's last name",
        access = {CitizenAccess.class}
    )
    private String applicantLastName;

    @CCD(
        label = "Applicant's email address",
        access = {CitizenAccess.class}
    )
    private String email;

    @CCD(
        label = "Applicant's postcode",
        access = {CitizenAccess.class}
    )
    private String postcode;

    @CCD(
        label = "Applicant applying for themselves or on behalf of someone else",
        access = {CitizenAccess.class}
    )
    private ApplicationType applicationType;

    @CCD(
        label = "What type of tenancy is the applicant applying about",
        access = {CitizenAccess.class}
    )
    private TenancyType tenancyType;

    @CCD(label = "Which state are you moving the case to?",
        typeOverride = FixedList,
        typeParameterOverride = "State",
        access = {SuperUserAccess.class}
    )
    private State targetState;

    @CCD(
        label = "Id of the document to remove",
        access = {CitizenAccess.class}
    )
    private String documentIdToDelete;

    @CCD(
        label = "Applicant's contact preferences",
        access = {CitizenAccess.class}
    )
    private ApplicantContactPreferences applicantContactPreferences;

    @CCD(
        label = "Tenant's details",
        access = {CitizenAccess.class}
    )
    private TenantDetails tenantDetails;

    @CCD(
        label = "Hearing and property inspection details",
        access = {CitizenAccess.class}
    )
    private HearingPropertyInspectionDetails hearingInspectionDetails;

    @CCD(
        label = "Notice of rent increase details",
        access = {CitizenAccess.class}
    )
    private NoticeOfRentIncreaseDetails noticeOfRentIncreaseDetails;

    @CCD(
        label = "Property details",
        access = {CitizenAccess.class}
    )
    private PropertyDetails propertyDetails;

    @CCD(
        label = "Rent details",
        access = {CitizenAccess.class}
    )
    private RentDetails rentDetails;

    @CCD(
        label = "Tenancy agreement details",
        access = {CitizenAccess.class}
    )
    private TenancyAgreementDetails tenancyAgreementDetails;

    @CCD(
        label = "Landlord details",
        access = {CitizenAccess.class}
    )
    private LandlordDetails landlordDetails;

    @CCD(
        label = "Extra support details",
        access = {CitizenAccess.class}
    )
    private ExtraSupportDetails extraSupportDetails;

    @CCD(
        label = "Help with fees details",
        access = {CitizenAccess.class}
    )
    private HelpWithFeesDetails helpWithFeesDetails;

    @CCD(
        label = "Landlord response",
        access = {CitizenAccess.class}
    )
    private LandlordResponse landlordResponse;

    @JsonProperty("TTL")
    @CCD(
        label = "Time to live",
        access = {SystemUserAccess.class}
    )
    private TTL ttl;

    @CCD(
        access = {CaseworkerAccess.class}
    )
    private String formattedPropertyAddress;

    @CCD(
        access = {CaseworkerAccess.class}
    )
    private String formattedCaseName;

    @CCD(
        access = {CaseworkerAccess.class},
        typeOverride = FieldType.MultiSelectList,
        typeParameterOverride = "VettingInformationType"
    )
    private Set<VettingInformationType> vettingInfoRequested;

    @CCD(
        typeOverride = FieldType.TextArea,
        access = {CaseworkerAccess.class}
    )
    private String vettingInfoOther;

    @CCD(
        access = {PaymentTabAccess.class},
        label = "Ways to pay"
    )
    private WaysToPay waysToPay;

    @CCD(
        access = {PaymentTabAccess.class},
        typeOverride = CasePaymentHistoryViewer
    )
    private String casePaymentHistoryViewer;

    @CCD(
        label = """
            Case Number: ${[CASE_REFERENCE]}<br>
            ${formattedPropertyAddress}<br>
            ${formattedCaseName}
            """,
        typeOverride = FieldType.Label,
        access = {CaseworkerAccess.class}
    )
    private String caseHeader;
}
