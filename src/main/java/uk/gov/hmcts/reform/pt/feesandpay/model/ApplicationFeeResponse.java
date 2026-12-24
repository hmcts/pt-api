package uk.gov.hmcts.reform.pt.feesandpay.model;

import lombok.Builder;
import lombok.Data;
import uk.gov.hmcts.reform.pt.entity.ApplicationFeeEntity;

import java.math.BigDecimal;

@Data
@Builder
public class ApplicationFeeResponse {
    private String serviceRequestReference;
    private BigDecimal amount;
    private String status;

    public static ApplicationFeeResponse from(ApplicationFeeEntity fee) {
        return ApplicationFeeResponse.builder()
            .serviceRequestReference(fee.getRequestReference())
            .amount(fee.getAmount())
            .status(fee.getStatus())
            .build();
    }
}
