package uk.gov.hmcts.reform.pt.feesandpay.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uk.gov.hmcts.reform.pt.entity.ApplicationFeeEntity;
import uk.gov.hmcts.reform.pt.feesandpay.model.ApplicationFeeResponse;
import uk.gov.hmcts.reform.pt.feesandpay.model.FeeDetails;
import uk.gov.hmcts.reform.pt.feesandpay.model.FeeType;
import uk.gov.hmcts.reform.pt.feesandpay.service.ApplicationFeeService;
import uk.gov.hmcts.reform.pt.feesandpay.service.FeeService;
import uk.gov.hmcts.reform.pt.security.SecurityContextService;

import java.util.UUID;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequestMapping("/fees")
@Tag(name = "Fees")
@RequiredArgsConstructor
public class FeeController {

    private final FeeService feeService;
    private final ApplicationFeeService applicationFeeService;
    private final SecurityContextService securityContextService;

    @GetMapping(path = "/{feeType}", produces = APPLICATION_JSON_VALUE)
    @Operation(
        summary = "Look up a fee from the Fees Register",
        security = {
            @SecurityRequirement(name = "AuthorizationToken"),
            @SecurityRequirement(name = "ServiceAuthorization")
        }
    )
    @ApiResponse(responseCode = "200", description = "Fee found")
    @ApiResponse(responseCode = "400", description = "Unknown fee type")
    @ApiResponse(responseCode = "401", description = "Invalid access token")
    @ApiResponse(responseCode = "403", description = "Invalid Service Authorization")
    @ApiResponse(responseCode = "502", description = "Fees Register lookup failed")
    public ResponseEntity<FeeDetails> getFee(
        @RequestHeader("Authorization") String authorization,
        @RequestHeader("ServiceAuthorization") String s2sToken,
        @PathVariable FeeType feeType) {
        return ResponseEntity.ok(feeService.getFee(feeType));
    }

    @PostMapping(path = "/{caseReference}/application-fee", produces = APPLICATION_JSON_VALUE)
    @Operation(
        summary = "Create or return the application fee service request for a case",
        security = {
            @SecurityRequirement(name = "AuthorizationToken"),
            @SecurityRequirement(name = "ServiceAuthorization")
        }
    )
    @ApiResponse(responseCode = "200", description = "Service request created or already exists")
    @ApiResponse(responseCode = "400", description = "Invalid case reference")
    @ApiResponse(responseCode = "401", description = "Invalid access token")
    @ApiResponse(responseCode = "403", description = "Invalid Service Authorization")
    @ApiResponse(responseCode = "404", description = "Case not found for user")
    public ResponseEntity<ApplicationFeeResponse> requestApplicationFee(
        @RequestHeader("Authorization") String authorization,
        @RequestHeader("ServiceAuthorization") String s2sToken,
        @PathVariable long caseReference
    ) {
        UUID userId = UUID.fromString(securityContextService.getCurrentUserDetails().getUid());
        ApplicationFeeEntity fee = applicationFeeService.requestApplicationFeeForApplicant(caseReference, userId);
        return ResponseEntity.ok(ApplicationFeeResponse.from(fee));
    }
}
