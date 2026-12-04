package uk.gov.hmcts.reform.pt.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.pt.exception.SecurityContextException;
import uk.gov.hmcts.reform.pt.idam.User;
import uk.gov.hmcts.reform.pt.idam.UserInfo;

import java.util.Optional;
import java.util.UUID;

@Service
public class SecurityContextService {

    public UserInfo getCurrentUserDetails() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null) {
            throw new SecurityContextException("No authentication instance found");
        }

        if (authentication.getPrincipal() instanceof User user) {
            return user.getUserDetails();
        } else {
            throw new SecurityContextException("Authentication principal is null or not of the expected type");
        }
    }

    public Optional<UUID> findCurrentUserIdamId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.getPrincipal() instanceof User user) {
            return Optional.of(UUID.fromString(user.getUserDetails().getUid()));
        }

        return Optional.empty();
    }

    public String getCurrentUserAuthToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null) {
            throw new SecurityContextException("No authentication instance found");
        }

        if (authentication.getPrincipal() instanceof User user) {
            return user.getAuthToken();
        } else {
            throw new SecurityContextException("Authentication principal is null or not of the expected type");
        }
    }
}
