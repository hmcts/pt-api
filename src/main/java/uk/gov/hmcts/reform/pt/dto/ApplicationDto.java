package uk.gov.hmcts.reform.pt.dto;

import lombok.Builder;
import lombok.Data;
import uk.gov.hmcts.reform.pt.ccd.domain.ApplicantContactPreferences;
import uk.gov.hmcts.reform.pt.ccd.domain.ApplicationType;
import uk.gov.hmcts.reform.pt.ccd.domain.ExtraSupportDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.HearingPropertyInspectionDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordResponse;
import uk.gov.hmcts.reform.pt.ccd.domain.NoticeOfRentIncreaseDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PropertyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.RentDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.State;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyAgreementDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyType;
import uk.gov.hmcts.reform.pt.ccd.domain.TenantDetails;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class ApplicationDto {
    private long caseReference;
    private LocalDateTime createdDate;
    private LocalDateTime submittedOn;
    private State state;
    private String applicationFirstName;
    private String applicationLastName;
    private String email;
    private String postcode;
    private UUID applicantIdamUserId;
    private ApplicationType applicationType;
    private TenancyType tenancyType;
    private ApplicantContactPreferences applicantContactPreferences;
    private TenantDetails tenantDetails;
    private LandlordDetailsDto landlordDetails;
    private RentDetails rentDetails;
    private PropertyDetails propertyDetails;
    private TenancyAgreementDetails tenancyAgreementDetails;
    private NoticeOfRentIncreaseDetails noticeOfRentIncreaseDetails;
    private HearingPropertyInspectionDetails hearingPropertyInspectionDetails;
    private ExtraSupportDetails extraSupportDetails;
    private LandlordResponse landlordResponse;
}
