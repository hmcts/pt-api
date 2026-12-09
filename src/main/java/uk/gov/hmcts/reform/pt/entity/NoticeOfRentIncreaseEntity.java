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

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "notice_of_rent_increase")
public class NoticeOfRentIncreaseEntity extends AuditableEntity {
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesOrNo receivedLandlordNoticeProposingNewRent;

    @Column(length = 500)
    private String noUploadOfNoticeProposingNewRentReason;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesOrNo rentIncreaseToCauseHardship;

    @Column(length = 500)
    private String rentIncreaseToCauseHardshipDetails;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private YesOrNo noticeLegallyValid;

    @Column(length = 500)
    private String noticeNotLegallyValidReason;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pt_case_id", unique = true)
    @JsonBackReference
    private PTCaseEntity ptCase;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_property_details_id", unique = true)
    @JsonBackReference
    private CasePropertyDetailsEntity casePropertyDetails;
}
