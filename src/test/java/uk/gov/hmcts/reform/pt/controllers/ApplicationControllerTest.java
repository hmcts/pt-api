package uk.gov.hmcts.reform.pt.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import uk.gov.hmcts.reform.pt.dto.ApplicationDto;
import uk.gov.hmcts.reform.pt.dto.EnrichedApplicationDto;
import uk.gov.hmcts.reform.pt.idam.IdamAuthenticator;
import uk.gov.hmcts.reform.pt.idam.UpstreamThrottling;
import uk.gov.hmcts.reform.pt.idam.User;
import uk.gov.hmcts.reform.pt.idam.UserInfo;
import uk.gov.hmcts.reform.pt.security.SecurityContextService;
import uk.gov.hmcts.reform.pt.service.CaseApplicationService;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.hmcts.reform.pt.ccd.domain.State.CASE_ISSUED;

@WebMvcTest(ApplicationController.class)
@AutoConfigureMockMvc(addFilters = false)
class ApplicationControllerTest {

    private static final String AUTH = "Bearer token";
    private static final String S2S = "Bearer s2s";
    private static final long CASE_REFERENCE = 1234567890123456L;

    @MockitoBean
    private SecurityContextService securityContextService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IdamAuthenticator idamAuthenticator;

    @MockitoBean
    private UpstreamThrottling upstreamThrottling;

    @MockitoBean
    private CaseApplicationService caseApplicationService;

    @Test
    void shouldGetApplicationsForUser() throws Exception {
        UUID userId = UUID.randomUUID();

        UserInfo userInfo = UserInfo.builder()
            .uid(userId.toString())
            .build();

        ApplicationDto application = ApplicationDto.builder()
            .caseReference(CASE_REFERENCE)
            .state(CASE_ISSUED)
            .build();

        when(securityContextService.getCurrentUserDetails()).thenReturn(userInfo);
        when(caseApplicationService.getCasesForUser(userId))
            .thenReturn(List.of(application));

        mockMvc.perform(get("/applications")
                            .header("Authorization", AUTH)
                            .header("ServiceAuthorization", S2S)
                            .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].caseReference").value(CASE_REFERENCE))
            .andExpect(jsonPath("$[0].state").value("CASE_ISSUED"));

        verify(securityContextService).getCurrentUserDetails();
        verify(caseApplicationService).getCasesForUser(userId);
    }

    @Test
    void shouldGetApplicationByCaseReference() throws Exception {
        EnrichedApplicationDto application = EnrichedApplicationDto.builder()
            .caseReference(CASE_REFERENCE)
            .state(CASE_ISSUED)
            .build();

        UserInfo userInfo = UserInfo.builder()
            .uid(UUID.randomUUID().toString())
            .build();
        User user = new User(AUTH, userInfo);

        when(securityContextService.getCurrentUserDetails()).thenReturn(userInfo);
        when(caseApplicationService.getCaseByCaseReference(eq(CASE_REFERENCE), any(UUID.class)))
            .thenReturn(application);

        mockMvc.perform(get("/applications/{caseReference}", CASE_REFERENCE)
                            .header("Authorization", AUTH)
                            .header("ServiceAuthorization", S2S)
                            .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.caseReference").value(CASE_REFERENCE))
            .andExpect(jsonPath("$.state").value("CASE_ISSUED"));

        verify(securityContextService).getCurrentUserDetails();
        verify(caseApplicationService).getCaseByCaseReference(eq(CASE_REFERENCE), any(UUID.class));
    }
}
