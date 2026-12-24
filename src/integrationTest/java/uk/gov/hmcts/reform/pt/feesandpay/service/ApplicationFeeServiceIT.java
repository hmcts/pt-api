package uk.gov.hmcts.reform.pt.feesandpay.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.domain.HelpWithFeesDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;
import uk.gov.hmcts.reform.pt.config.AbstractPostgresContainerIT;
import uk.gov.hmcts.reform.pt.entity.ApplicationFeeEntity;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.FeeHelpWithFeesEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.feesandpay.model.FeeDetails;
import uk.gov.hmcts.reform.pt.repository.ApplicationFeeRepository;
import uk.gov.hmcts.reform.pt.repository.FeeHelpWithFeesRepository;
import uk.gov.hmcts.reform.pt.repository.PTCaseRepository;
import uk.gov.hmcts.reform.pt.service.PTCaseService;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.pt.ccd.domain.PartyRole.APPLICANT;
import static uk.gov.hmcts.reform.pt.feesandpay.model.FeeType.APPLICATION_FEE;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class ApplicationFeeServiceIT extends AbstractPostgresContainerIT {

    @Autowired
    private ApplicationFeeService applicationFeeService;
    @Autowired
    private PTCaseRepository ptCaseRepository;
    @Autowired
    private ApplicationFeeRepository applicationFeeRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private PTCaseService ptCaseService;
    @Autowired
    private FeeHelpWithFeesRepository feeHelpWithFeesRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private FeeService feeService;
    @MockitoBean
    private PaymentService paymentService;

    private long caseReference;
    private String serviceRequestReference;

    @BeforeEach
    void setUp() {
        caseReference = 1_000_000_000_000_000L + ThreadLocalRandom.current().nextLong(999_999_999_999_999L);
        PTCaseEntity ptCase = PTCaseEntity.builder().caseReference(caseReference).build();
        CasePartyEntity applicant = CasePartyEntity.builder()
            .firstName("Jane")
            .lastName("Smith")
            .casePartyRole(APPLICANT)
            .ptCase(ptCase)
            .build();
        ptCase.getParties().add(applicant);
        ptCaseRepository.save(ptCase);

        serviceRequestReference = "2026-" + caseReference;
        FeeDetails fee = FeeDetails.builder()
            .code("FEE0569")
            .version(1)
            .feeAmount(new BigDecimal("47.00"))
            .build();
        when(feeService.getFee(APPLICATION_FEE)).thenReturn(fee);
        when(paymentService.createServiceRequest(caseReference, fee, "Jane Smith"))
            .thenReturn(serviceRequestReference);
    }

    @Test
    void shouldSaveApplicationFeeLinkedToPTCase() {
        applicationFeeService.requestApplicationFee(caseReference);

        ApplicationFeeEntity saved = applicationFeeRepository.findByRequestReference(serviceRequestReference)
            .orElseThrow();
        assertThat(saved.getAmount()).isEqualByComparingTo("47.00");
        assertThat(saved.getStatus()).isEqualTo("Not paid");
        assertThat(saved.getRequestDate()).isNotNull();

        String requestReference = transactionTemplate.execute(status -> ptCaseRepository
            .findByApplicationFeeId(saved.getId())
            .orElseThrow()
            .getApplicationFee()
            .getRequestReference());

        assertThat(requestReference).isEqualTo(serviceRequestReference);
    }

    @Test
    void shouldReturnExistingApplicationFeeWhenRequestedTwice() {
        ApplicationFeeEntity first = applicationFeeService.requestApplicationFee(caseReference);
        ApplicationFeeEntity second = applicationFeeService.requestApplicationFee(caseReference);

        assertThat(second.getId()).isEqualTo(first.getId());
        verify(paymentService, times(1)).createServiceRequest(anyLong(), any(FeeDetails.class), anyString());
    }

    @Test
    void shouldKeepHelpWithFeesWhenApplicationFeeIsRequested() {
        saveHelpWithFees();
        FeeHelpWithFeesEntity before = findHelpWithFees();

        ApplicationFeeEntity requested = applicationFeeService.requestApplicationFee(caseReference);

        FeeHelpWithFeesEntity after = findHelpWithFees();
        assertThat(requested.getId()).isEqualTo(before.getApplicationFee().getId());
        assertThat(requested.getRequestReference()).isEqualTo(serviceRequestReference);
        assertThat(after.getId()).isEqualTo(before.getId());
        assertThat(after.getNeedHelpWithFees()).isEqualTo(YesOrNo.YES);
        assertThat(after.getAppliedForHelpWithFees()).isEqualTo(YesOrNo.NO);
        assertThat(after.getReferenceNumber()).isEqualTo("HWF-A1B-23C");
    }

    @Test
    void shouldDeleteApplicationFeeAndHelpWithFeesWithCase() {
        saveHelpWithFees();
        FeeHelpWithFeesEntity helpWithFees = findHelpWithFees();

        ptCaseService.deleteCase(caseReference);

        assertThat(ptCaseRepository.findByCaseReference(caseReference)).isEmpty();
        assertThat(applicationFeeRepository.findById(helpWithFees.getApplicationFee().getId())).isEmpty();
        assertThat(feeHelpWithFeesRepository.findById(helpWithFees.getId())).isEmpty();
    }

    @Test
    void shouldCreateOneServiceRequestWhenRequestedConcurrently() throws Exception {
        CountDownLatch firstCallInCcpay = new CountDownLatch(1);
        CountDownLatch releaseCcpay = new CountDownLatch(1);
        when(paymentService.createServiceRequest(eq(caseReference), any(FeeDetails.class), anyString()))
            .thenAnswer(invocation -> {
                firstCallInCcpay.countDown();
                releaseCcpay.await(10, TimeUnit.SECONDS);
                return serviceRequestReference;
            });

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            final Future<ApplicationFeeEntity> first = pool.submit(() -> {
                start.await();
                return applicationFeeService.requestApplicationFee(caseReference);
            });
            final Future<ApplicationFeeEntity> second = pool.submit(() -> {
                start.await();
                return applicationFeeService.requestApplicationFee(caseReference);
            });
            start.countDown();

            assertThat(firstCallInCcpay.await(10, TimeUnit.SECONDS)).isTrue();
            waitForABlockedLock();
            releaseCcpay.countDown();

            ApplicationFeeEntity firstResult = first.get(10, TimeUnit.SECONDS);
            ApplicationFeeEntity secondResult = second.get(10, TimeUnit.SECONDS);

            verify(paymentService, times(1)).createServiceRequest(anyLong(), any(FeeDetails.class), anyString());
            assertThat(firstResult.getRequestReference()).isEqualTo(serviceRequestReference);
            assertThat(secondResult.getRequestReference()).isEqualTo(serviceRequestReference);
            assertThat(jdbcTemplate.queryForObject(
                "select count(*) from application_fee where request_reference = ?",
                Integer.class, serviceRequestReference)).isEqualTo(1);
        } finally {
            releaseCcpay.countDown();
            pool.shutdownNow();
        }
    }

    private void waitForABlockedLock() throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5_000;
        while (System.currentTimeMillis() < deadline) {
            Integer waiting = jdbcTemplate.queryForObject(
                "select count(*) from pg_locks where not granted", Integer.class);
            if (waiting != null && waiting > 0) {
                return;
            }
            Thread.sleep(50);
        }
    }

    private void saveHelpWithFees() {
        ptCaseService.updateCase(caseReference, PTCase.builder()
            .helpWithFeesDetails(HelpWithFeesDetails.builder()
                                     .needHelpWithFees(YesOrNo.YES)
                                     .appliedForHelpWithFees(YesOrNo.NO)
                                     .referenceNumber("HWF-A1B-23C")
                                     .build())
            .build());
    }

    private FeeHelpWithFeesEntity findHelpWithFees() {
        return transactionTemplate.execute(status -> ptCaseRepository.findByCaseReference(caseReference)
            .orElseThrow()
            .getApplicationFee()
            .getHelpWithFees());
    }
}
