package uk.gov.hmcts.reform.pt.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.reform.ccd.client.CaseAssignmentApi;
import uk.gov.hmcts.reform.ccd.client.model.CaseAssignmentUserRoleWithOrganisation;
import uk.gov.hmcts.reform.ccd.client.model.CaseAssignmentUserRolesRequest;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole;
import uk.gov.hmcts.reform.pt.security.IdamTokenProvider;

import java.util.List;
import java.util.UUID;

@Service
public class CaseRoleAssignmentService {

    private final CaseAssignmentApi caseAssignmentApi;
    private final AuthTokenGenerator authTokenGenerator;
    private final IdamTokenProvider systemUpdateUserTokenProvider;

    public CaseRoleAssignmentService(
        CaseAssignmentApi caseAssignmentApi,
        AuthTokenGenerator authTokenGenerator,
        @Qualifier("systemUpdateUserTokenProvider") IdamTokenProvider systemUpdateUserTokenProvider
    ) {
        this.caseAssignmentApi = caseAssignmentApi;
        this.authTokenGenerator = authTokenGenerator;
        this.systemUpdateUserTokenProvider = systemUpdateUserTokenProvider;
    }

    public void assignCaseRole(long caseReference, UUID userId, UserRole role) {
        CaseAssignmentUserRolesRequest request = CaseAssignmentUserRolesRequest.builder()
            .caseAssignmentUserRolesWithOrganisation(List.of(
                CaseAssignmentUserRoleWithOrganisation.builder()
                    .caseDataId(String.valueOf(caseReference))
                    .userId(userId.toString())
                    .caseRole(role.getRole())
                    .build()))
            .build();

        caseAssignmentApi.addCaseUserRoles(
            systemUpdateUserTokenProvider.getAuthToken(),
            authTokenGenerator.generate(),
            request);
    }
}
