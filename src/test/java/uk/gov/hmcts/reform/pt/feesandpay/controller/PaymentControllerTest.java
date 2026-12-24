package uk.gov.hmcts.reform.pt.feesandpay.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import uk.gov.hmcts.reform.pt.exception.CaseNotFoundException;
import uk.gov.hmcts.reform.pt.feesandpay.exception.FeeAlreadyPaidException;
import uk.gov.hmcts.reform.pt.feesandpay.exception.FeePaymentNotFoundException;
import uk.gov.hmcts.reform.pt.feesandpay.model.CardPaymentStatusResponse;
import uk.gov.hmcts.reform.pt.feesandpay.model.CreateCardPaymentRequest;
import uk.gov.hmcts.reform.pt.feesandpay.model.CreateCardPaymentResponse;
import uk.gov.hmcts.reform.pt.feesandpay.service.ApplicationFeeService;
import uk.gov.hmcts.reform.pt.idam.IdamAuthenticator;
import uk.gov.hmcts.reform.pt.idam.UpstreamThrottling;
import uk.gov.hmcts.reform.pt.idam.UserInfo;
import uk.gov.hmcts.reform.pt.security.SecurityContextService;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
class PaymentControllerTest {

    private static final String S2S_TOKEN = "Bearer s2s-token";
    private static final String SERVICE_REQUEST_REFERENCE = "2026-1234567890";
    private static final String PAYMENT_REFERENCE = "RC-1234-5678-9012-3456";
    private static final long CASE_REFERENCE = 1234567890123456L;
    private static final UUID USER_ID = UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final String CARD_PAYMENT_URL =
        "/payment/service-request/" + SERVICE_REQUEST_REFERENCE + "/card-payment";
    private static final String STATUS_URL = "/payment/card-payment/" + PAYMENT_REFERENCE + "/status";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IdamAuthenticator idamAuthenticator;

    @MockitoBean
    private SecurityContextService securityContextService;

    @MockitoBean
    private UpstreamThrottling upstreamThrottling;

    @MockitoBean
    private ApplicationFeeService applicationFeeService;

    @BeforeEach
    void setUp() {
        when(securityContextService.getCurrentUserDetails())
            .thenReturn(UserInfo.builder().uid(USER_ID.toString()).build());
    }

    @Test
    void shouldCreateCardPaymentRequestForCurrentUser() throws Exception {
        when(applicationFeeService.createCardPaymentForApplicant(eq(SERVICE_REQUEST_REFERENCE),
                                                                 any(CreateCardPaymentRequest.class),
                                                                 eq(USER_ID)))
            .thenReturn(CreateCardPaymentResponse.builder()
                            .paymentReference(PAYMENT_REFERENCE)
                            .status("Initiated")
                            .nextUrl("https://card.payments.service.gov.uk/secure/abc")
                            .build());

        postValidCardPaymentRequest()
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.paymentReference").value(PAYMENT_REFERENCE))
            .andExpect(jsonPath("$.status").value("Initiated"))
            .andExpect(jsonPath("$.nextUrl").value("https://card.payments.service.gov.uk/secure/abc"));
    }

    @ParameterizedTest(name = "missing {0}")
    @ValueSource(strings = {"language", "returnUrl"})
    void shouldReturnBadRequestWhenRequiredFieldMissing(String missingField) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of(
            "language", "en",
            "returnUrl", "https://pt/payment/return"
        ));
        body.remove(missingField);

        mockMvc.perform(post(CARD_PAYMENT_URL)
                            .header("ServiceAuthorization", S2S_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isBadRequest());

        verify(applicationFeeService, never()).createCardPaymentForApplicant(anyString(), any(), any());
    }

    @Test
    void shouldReturnNotFoundWhenNoApplicationFee() throws Exception {
        when(applicationFeeService.createCardPaymentForApplicant(eq(SERVICE_REQUEST_REFERENCE), any(), eq(USER_ID)))
            .thenThrow(new FeePaymentNotFoundException("No fee payment entity found for " + SERVICE_REQUEST_REFERENCE));

        postValidCardPaymentRequest().andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundWhenCreatingPaymentForAnotherUsersCase() throws Exception {
        when(applicationFeeService.createCardPaymentForApplicant(eq(SERVICE_REQUEST_REFERENCE), any(), eq(USER_ID)))
            .thenThrow(new CaseNotFoundException(CASE_REFERENCE));

        postValidCardPaymentRequest().andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnConflictWhenAlreadyPaid() throws Exception {
        when(applicationFeeService.createCardPaymentForApplicant(eq(SERVICE_REQUEST_REFERENCE), any(), eq(USER_ID)))
            .thenThrow(new FeeAlreadyPaidException(SERVICE_REQUEST_REFERENCE));

        postValidCardPaymentRequest().andExpect(status().isConflict());
    }

    @Test
    void shouldGetCardPaymentStatusForCurrentUser() throws Exception {
        when(applicationFeeService.getCardPaymentStatusForApplicant(PAYMENT_REFERENCE, USER_ID))
            .thenReturn(CardPaymentStatusResponse.builder().status("Success").build());

        mockMvc.perform(get(STATUS_URL).header("ServiceAuthorization", S2S_TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("Success"));
    }

    @Test
    void shouldReturnNotFoundWhenPaymentReferenceUnknown() throws Exception {
        when(applicationFeeService.getCardPaymentStatusForApplicant(PAYMENT_REFERENCE, USER_ID))
            .thenThrow(new FeePaymentNotFoundException("No fee payment entity found for " + PAYMENT_REFERENCE));

        mockMvc.perform(get(STATUS_URL).header("ServiceAuthorization", S2S_TOKEN))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundWhenCheckingStatusForAnotherUsersCase() throws Exception {
        when(applicationFeeService.getCardPaymentStatusForApplicant(PAYMENT_REFERENCE, USER_ID))
            .thenThrow(new CaseNotFoundException(CASE_REFERENCE));

        mockMvc.perform(get(STATUS_URL).header("ServiceAuthorization", S2S_TOKEN))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundWhenPaymentUnknownToPaymentApi() throws Exception {
        Request request = Request.create(Request.HttpMethod.GET, "/card-payments/RC-unknown/status",
                                         Map.of(), null, StandardCharsets.UTF_8, null);
        when(applicationFeeService.getCardPaymentStatusForApplicant("RC-unknown", USER_ID))
            .thenThrow(new FeignException.NotFound("Not found", request, null, Map.of()));

        mockMvc.perform(get("/payment/card-payment/RC-unknown/status")
                            .header("ServiceAuthorization", S2S_TOKEN))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Payment not found"));
    }

    private ResultActions postValidCardPaymentRequest() throws Exception {
        return mockMvc.perform(post(CARD_PAYMENT_URL)
                                   .header("ServiceAuthorization", S2S_TOKEN)
                                   .contentType(MediaType.APPLICATION_JSON)
                                   .content("""
                                   {"language": "en", "returnUrl": "https://pt/payment/return"}
                                   """));
    }
}
