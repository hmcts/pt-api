package uk.gov.hmcts.reform.pt.idam;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import uk.gov.hmcts.reform.pt.exception.InvalidAuthTokenException;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
public class IdamAuthenticationFilter extends OncePerRequestFilter {

    private static final List<String> FILTER_PATHS = List.of("/ccd",
                                                             "/callbacks",
                                                             "/testing-support",
                                                             "/applications",
                                                             "/respondent/applications",
                                                             "/cases",
                                                             "/fees");

    private final IdamAuthenticator idamAuthenticator;

    public IdamAuthenticationFilter(IdamAuthenticator idamAuthenticator) {
        this.idamAuthenticator = idamAuthenticator;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return FILTER_PATHS.stream()
            .noneMatch(path -> request.getRequestURI().startsWith(path));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String authToken = request.getHeader(HttpHeaders.AUTHORIZATION);

        try {
            User user = idamAuthenticator.validateAuthToken(authToken);
            Authentication authentication =
                new UsernamePasswordAuthenticationToken(user, null, authorities(user));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (InvalidAuthTokenException ex) {
            log.warn("Authorization failed: {}", ex.getMessage());
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
        }
    }

    private static List<SimpleGrantedAuthority> authorities(User user) {
        return Optional.ofNullable(user.getUserDetails())
            .map(UserInfo::getRoles)
            .orElseGet(List::of)
            .stream()
            .map(SimpleGrantedAuthority::new)
            .toList();
    }
}
