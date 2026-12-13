package com.etiqa.emoney.modules.authentication.service;

import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.authentication.dto.LoginForm;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.authentication.repository.UserAccountRepository;
import com.etiqa.emoney.security.AccountPrincipal;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.util.WebUtils;

@Service
public class SignInService {
    private static final String CHALLENGE = SignInService.class.getName() + ".challenge";
    private static final String INVALID_CODE = "Verification failed or expired. Sign in again for a new code.";
    private final AuthenticationManager authentication;
    private final UserAccountRepository accounts;
    private final DemoCodeDelivery delivery;
    private final HttpSessionSecurityContextRepository contexts;
    private final HttpSessionCsrfTokenRepository csrfTokens;
    private final SecureRandom random = new SecureRandom();
    private final Cache<String, AtomicInteger> attempts = Caffeine.newBuilder()
            .maximumSize(20_000).expireAfterWrite(Duration.ofMinutes(5)).build();

    public SignInService(AuthenticationManager authentication, UserAccountRepository accounts,
                         DemoCodeDelivery delivery, HttpSessionSecurityContextRepository contexts,
                         HttpSessionCsrfTokenRepository csrfTokens) {
        this.authentication = authentication;
        this.accounts = accounts;
        this.delivery = delivery;
        this.contexts = contexts;
        this.csrfTokens = csrfTokens;
    }

    public void start(LoginForm form, HttpServletRequest request) {
        HttpSession session = request.getSession();
        synchronized (WebUtils.getSessionMutex(session)) {
            session.removeAttribute(CHALLENGE);
            String username = form.username().toLowerCase(Locale.ROOT);
            if (overLimit("ip:" + request.getRemoteAddr(), 50) || overLimit("user:" + username, 12)) {
                throw new WorkflowException("Too many sign-in attempts. Try again in five minutes.");
            }
            try {
                authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                        username, form.password()));
            } catch (AuthenticationException | IllegalArgumentException failure) {
                throw new WorkflowException("The username or password is incorrect.");
            }
            UserAccount account = accounts.findByUsername(username).orElseThrow();
            String code = "%06d".formatted(random.nextInt(1_000_000));
            request.changeSessionId();
            delivery.send(account.getEmail(), code);
            session.setAttribute(CHALLENGE, new Challenge(account.getId(), digest(code),
                    Instant.now().plus(Duration.ofMinutes(5))));
        }
    }

    public boolean hasChallenge(HttpSession session) {
        return session != null && session.getAttribute(CHALLENGE) instanceof Challenge challenge
                && Instant.now().isBefore(challenge.expiresAt());
    }

    public void verify(String code, HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new WorkflowException(INVALID_CODE);
        }
        synchronized (WebUtils.getSessionMutex(session)) {
            Challenge challenge = (Challenge) session.getAttribute(CHALLENGE);
            session.removeAttribute(CHALLENGE);
            if (challenge == null || !Instant.now().isBefore(challenge.expiresAt())
                    || !code.matches("[0-9]{6}") || !MessageDigest.isEqual(challenge.codeHash(), digest(code))) {
                throw new WorkflowException(INVALID_CODE);
            }

            UserAccount account = accounts.findById(challenge.accountId()).filter(UserAccount::isActive)
                    .orElseThrow(() -> new WorkflowException(INVALID_CODE));
            request.changeSessionId();
            csrfTokens.saveToken(null, request, response);
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    new AccountPrincipal(account), null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole().name()))));
            SecurityContextHolder.setContext(context);
            contexts.saveContext(context, request, response);
            attempts.invalidate("user:" + account.getUsername());
        }
    }

    private boolean overLimit(String key, int limit) {
        return attempts.get(key, ignored -> new AtomicInteger()).incrementAndGet() > limit;
    }

    private static byte[] digest(String code) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private record Challenge(long accountId, byte[] codeHash, Instant expiresAt) implements Serializable {
    }
}
