package uk.gov.hmcts.reform.pt.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "application_fee")
public class ApplicationFeeEntity extends AuditableEntity {
    @Column(length = 100)
    private String requestReference;

    /** When the ccpay service request was created. Set once per case. */
    private LocalDateTime requestDate;

    private BigDecimal amount;

    @Column(length = 100)
    private String status;

    /** ccpay payment reference: the latest attempt, or the payment that paid once status is Paid. */
    @Column(length = 100)
    private String externalReference;

    /** When the latest GOV.UK Pay card payment was started. Overwritten on each retry. */
    private LocalDateTime paymentAttemptDate;

    @OneToOne(mappedBy = "applicationFee", cascade = CascadeType.ALL)
    @JsonManagedReference
    private FeeHelpWithFeesEntity helpWithFees;
}
