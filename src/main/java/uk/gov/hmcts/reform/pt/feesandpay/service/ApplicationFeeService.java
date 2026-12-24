package uk.gov.hmcts.reform.pt.feesandpay.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.reform.pt.entity.ApplicationFeeEntity;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.exception.CaseNotFoundException;
import uk.gov.hmcts.reform.pt.exception.InvalidCaseReferenceException;
import uk.gov.hmcts.reform.pt.feesandpay.exception.FeePaymentNotFoundException;
import uk.gov.hmcts.reform.pt.feesandpay.model.CardPaymentStatusResponse;
import uk.gov.hmcts.reform.pt.feesandpay.model.CreateCardPaymentRequest;
import uk.gov.hmcts.reform.pt.feesandpay.model.CreateCardPaymentResponse;
import uk.gov.hmcts.reform.pt.feesandpay.model.FeeDetails;
import uk.gov.hmcts.reform.pt.repository.ApplicationFeeRepository;
import uk.gov.hmcts.reform.pt.repository.CasePartyRepository;
import uk.gov.hmcts.reform.pt.repository.PTCaseRepository;
import uk.gov.hmcts.reform.pt.service.CasePartyService;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

import static uk.gov.hmcts.reform.pt.ccd.domain.PartyRole.APPLICANT;
import static uk.gov.hmcts.reform.pt.feesandpay.model.FeeType.APPLICATION_FEE;
import static uk.gov.hmcts.reform.pt.feesandpay.model.PaymentStatus.NOT_PAID;
import static uk.gov.hmcts.reform.pt.util.CaseReferenceUtils.isValidCaseReference;

@Service
@RequiredArgsConstructor
public class ApplicationFeeService {

    private final CasePartyService casePartyService;
    private final FeeService feeService;
    private final PaymentService paymentService;
    private final PTCaseRepository ptCaseRepository;
    private final CasePartyRepository casePartyRepository;
    private final ApplicationFeeRepository applicationFeeRepository;
    private final Clock clock;

    @Transactional
    public ApplicationFeeEntity requestApplicationFee(long caseReference) {
        PTCaseEntity ptCase = ptCaseRepository.findByCaseReferenceForUpdate(caseReference)
            .orElseThrow(() -> new CaseNotFoundException(caseReference));

        ApplicationFeeEntity existing = ptCase.getApplicationFee();
        if (existing != null && existing.getRequestReference() != null) {
            return existing;
        }

        String responsibleParty = casePartyService.getPartyForCaseByRole(ptCase, APPLICANT)
            .map(applicant -> applicant.getFirstName() + " " + applicant.getLastName())
            .orElseThrow(() -> new IllegalStateException("No applicant on case " + caseReference));

        FeeDetails fee = feeService.getFee(APPLICATION_FEE);
        String requestReference = paymentService.createServiceRequest(caseReference, fee, responsibleParty);

        ApplicationFeeEntity applicationFee = existing != null
            ? existing
            : ApplicationFeeEntity.builder().build();
        applicationFee.setRequestReference(requestReference);
        applicationFee.setRequestDate(LocalDateTime.now(clock));
        applicationFee.setAmount(fee.getFeeAmount());
        applicationFee.setStatus(NOT_PAID.getValue());

        ApplicationFeeEntity savedEntity = applicationFeeRepository.save(applicationFee);
        ptCase.setApplicationFee(savedEntity);
        ptCaseRepository.save(ptCase);

        return savedEntity;
    }

    @Transactional
    public ApplicationFeeEntity requestApplicationFeeForApplicant(long caseReference, UUID userId) {
        assertApplicant(caseReference, userId);
        return requestApplicationFee(caseReference);
    }

    public CreateCardPaymentResponse createCardPaymentForApplicant(String serviceRequestReference,
                                                                   CreateCardPaymentRequest request,
                                                                   UUID userId) {
        ApplicationFeeEntity fee = applicationFeeRepository.findByRequestReference(serviceRequestReference)
            .orElseThrow(() -> new FeePaymentNotFoundException(
                "No fee payment entity found for " + serviceRequestReference
            ));
        assertApplicant(caseReferenceFor(fee), userId);
        return paymentService.createCardPaymentRequest(serviceRequestReference, request);
    }

    public CardPaymentStatusResponse getCardPaymentStatusForApplicant(String paymentReference, UUID userId) {
        ApplicationFeeEntity fee = applicationFeeRepository.findByExternalReference(paymentReference)
            .orElseThrow(() -> new FeePaymentNotFoundException("No fee payment entity found for " + paymentReference));
        assertApplicant(caseReferenceFor(fee), userId);
        return paymentService.getCardPaymentStatus(paymentReference);
    }

    private long caseReferenceFor(ApplicationFeeEntity fee) {
        return ptCaseRepository.findByApplicationFeeId(fee.getId())
            .map(PTCaseEntity::getCaseReference)
            .orElseThrow(() -> new FeePaymentNotFoundException("No case found for application fee " + fee.getId()));
    }

    private void assertApplicant(long caseReference, UUID userId) {
        if (!isValidCaseReference(caseReference)) {
            throw new InvalidCaseReferenceException(caseReference);
        }
        CasePartyEntity party = casePartyRepository.findByIdamIdAndCaseReference(caseReference, userId)
            .orElseThrow(() -> new CaseNotFoundException(caseReference));
        if (party.getCasePartyRole() != APPLICANT) {
            throw new CaseNotFoundException(caseReference);
        }
    }
}
