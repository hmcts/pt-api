package uk.gov.hmcts.reform.pt.feesandpay.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import uk.gov.hmcts.reform.pt.feesandpay.exception.FeeNotFoundException;
import uk.gov.hmcts.reform.pt.feesandpay.model.FeeDetails;
import uk.gov.hmcts.reform.pt.feesandpay.service.ApplicationFeeService;
import uk.gov.hmcts.reform.pt.feesandpay.service.FeeService;
import uk.gov.hmcts.reform.pt.idam.IdamAuthenticator;
import uk.gov.hmcts.reform.pt.idam.UpstreamThrottling;
import uk.gov.hmcts.reform.pt.security.SecurityContextService;

import java.math.BigDecimal;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.hmcts.reform.pt.feesandpay.model.FeeType.APPLICATION_FEE;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@WebMvcTest(FeeController.class)
@AutoConfigureMockMvc(addFilters = false)
class FeeControllerTest {

    private static final String S2S_TOKEN = "Bearer s2s-token";
    private static final String USER_TOKEN = "Bearer user-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IdamAuthenticator idamAuthenticator;

    @MockitoBean
    private SecurityContextService securityContextService;

    @MockitoBean
    private UpstreamThrottling upstreamThrottling;

    @MockitoBean
    private FeeService feeService;

    @MockitoBean
    private ApplicationFeeService applicationFeeService;

    @Test
    void shouldReturnFeeDetails() throws Exception {
        FeeDetails fee = FeeDetails.builder()
            .code("FEE0123")
            .description("Determination of rent")
            .feeAmount(new BigDecimal("404.00"))
            .version(2)
            .build();
        when(feeService.getFee(APPLICATION_FEE)).thenReturn(fee);

        mockMvc.perform(get("/fees/APPLICATION_FEE")
                            .header("Authorization", USER_TOKEN)
                            .header("ServiceAuthorization", S2S_TOKEN))
            .andExpect(status().isOk())
            .andExpect(content().contentType(APPLICATION_JSON))
            .andExpect(jsonPath("$.code").value("FEE0123"))
            .andExpect(jsonPath("$.description").value("Determination of rent"))
            .andExpect(jsonPath("$.feeAmount").value(404.00))
            .andExpect(jsonPath("$.version").value(2));

        verify(feeService).getFee(APPLICATION_FEE);
    }

    @Test
    void shouldReturnBadRequestForUnknownFeeType() throws Exception {
        mockMvc.perform(get("/fees/NOT_A_FEE")
                            .header("Authorization", USER_TOKEN)
                            .header("ServiceAuthorization", S2S_TOKEN))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(feeService);
    }

    @Test
    void shouldReturnBadGatewayWhenLookupFails() throws Exception {
        when(feeService.getFee(APPLICATION_FEE)).thenThrow(new FeeNotFoundException("boom"));

        mockMvc.perform(get("/fees/APPLICATION_FEE")
                            .header("Authorization", USER_TOKEN)
                            .header("ServiceAuthorization", S2S_TOKEN))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.message").value("Unable to retrieve fee"));
    }
}
