package uk.gov.hmcts.reform.pt.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyType;
import uk.gov.hmcts.reform.pt.ccd.domain.YesNoNotSure;

import java.time.LocalDateTime;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "tenancy_details")
public class TenancyDetailsEntity extends AuditableEntity {
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesOrNo documentUploaded;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private TenancyType tenancyType;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesOrNo additionalServicesProvidedInTenancy;

    @Column(length = 500)
    private String additionalServicesProvidedInTenancyDetails;

    @Column(length = 500)
    private String landlordRepairsDetails;

    @Column(length = 500)
    private String tenantRepairsDetails;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesNoNotSure anyTenantsMadePropertyRepairs;

    @Column(length = 500)
    private String tenantsPropertyRepairsDetails;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesOrNo otherFacilitiesAvailable;

    @Column(length = 500)
    private String otherFacilitiesDetails;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesOrNo furnitureProvidedInTenancy;

    @Column(length = 500)
    private String furnitureProvidedInTenancyDetails;

    private LocalDateTime tenancyEndDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesNoNotSure currentTenancyReplaceOriginalTenancy;

    private LocalDateTime originalTenancyStartDate;

    private LocalDateTime currentTenancyStartDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesOrNo tribunalPreviouslyDeterminedTenancyRent;

    @Column(length = 30)
    private String previousTribunalCaseReference;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesOrNo copyOfTenancyAgreement;

    @Column(length = 500)
    private String noTenancyAgreementReason;

    @Column(length = 5000)
    private String repairsResponsibleByTenantDetails;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_property_details_id", unique = true)
    @JsonBackReference
    private CasePropertyDetailsEntity casePropertyDetails;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_property_address_id")
    private CasePropertyAddressEntity casePropertyAddress;
}
