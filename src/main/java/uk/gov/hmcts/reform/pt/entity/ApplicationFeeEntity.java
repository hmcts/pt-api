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

    private LocalDateTime requestDate;

    private BigDecimal amount;

    @Column(length = 100)
    private String status;

    @Column(length = 100)
    private String externalReference;

    @OneToOne(mappedBy = "applicationFee", cascade = CascadeType.ALL)
    @JsonManagedReference
    private FeeHelpWithFeesEntity helpWithFees;
}
