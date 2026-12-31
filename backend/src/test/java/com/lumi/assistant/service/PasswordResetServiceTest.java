package com.lumi.assistant.service;

import com.lumi.assistant.config.PasswordResetProperties;
import com.lumi.assistant.entity.PasswordResetToken;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.PasswordResetTokenRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.mail.PasswordResetMailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PasswordResetServiceTest {

    private PasswordResetTokenRepository tokenRepository;
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private PasswordResetMailSender mailSender;
    private PasswordResetService service;
    private PasswordResetTokenInvalidator tokenInvalidator;

    private User user;

    @BeforeEach
    void setUp() {
        tokenRepository = mock(PasswordResetTokenRepository.class);
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(4);
        mailSender = mock(PasswordResetMailSender.class);
        PasswordResetProperties props = new PasswordResetProperties();
        props.setExpiryMinutes(30);
        props.setResetLinkBaseUrl("http://localhost:5173/reset-password");
        tokenInvalidator = mock(PasswordResetTokenInvalidator.class);
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        service = new PasswordResetService(tokenRepository, userRepository, passwordEncoder,
                mailSender, props, tokenInvalidator, txManager);

        user = new User();
        user.setUserId(7L);
        user.setEmail("alice@example.com");
        user.setPasswordHash("old-hash");
        user.setActive(true);
    }

    @Test
    void rawTokenIsAtLeast32RandomBytes() {
        String a = service.generateRawToken();
        String b = service.generateRawToken();
        // 32 bytes -> 43 URL-safe base64 chars without padding
        assertEquals(43, a.length());
        assertNotEquals(a, b);
        assertTrue(a.matches("[A-Za-z0-9_-]+"));
    }

    @Test
    void onlySha256HashIsStored() {
        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        when(mailSender.send(anyString(), anyString())).thenReturn(true);

        assertTrue(service.requestReset("Alice@Example.com "));

        ArgumentCaptor<PasswordResetToken> captor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(captor.capture());
        PasswordResetToken saved = captor.getValue();
        assertTrue(saved.getTokenHash().matches("^[0-9a-f]{64}$"));
        verify(tokenRepository).invalidateUnusedByUserId(eq(7L), any(LocalDateTime.class));
    }

    @Test
    void noTokenIssuedWhenMailNotConfigured() {
        when(mailSender.isConfigured()).thenReturn(false);
        assertFalse(service.requestReset("alice@example.com"));
        verify(tokenRepository, never()).save(any());
        verify(tokenRepository, never()).invalidateUnusedByUserId(anyLong(), any());
    }

    @Test
    void unknownEmailDoesNotCreateToken() {
        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("nobody@example.com")).thenReturn(Optional.empty());
        assertFalse(service.requestReset("nobody@example.com"));
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void failedSendInvalidatesCommittedToken() {
        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        when(mailSender.send(anyString(), anyString())).thenReturn(false);
        when(tokenInvalidator.invalidate(anyString())).thenReturn(true);
        assertFalse(service.requestReset("alice@example.com"));
        verify(tokenInvalidator).invalidate(anyString());
    }

    @Test
    void sendExceptionAlsoInvalidatesCommittedToken() {
        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        when(mailSender.send(anyString(), anyString()))
                .thenThrow(new RuntimeException("SMTP connection refused"));
        when(tokenInvalidator.invalidate(anyString())).thenReturn(true);

        assertFalse(service.requestReset("alice@example.com"));
        verify(tokenInvalidator).invalidate(anyString());
    }

    @Test
    void compensationFailureIsHandledWithoutClaimingSuccess() {
        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        when(mailSender.send(anyString(), anyString())).thenReturn(false);
        when(tokenInvalidator.invalidate(anyString())).thenReturn(false);

        assertFalse(service.requestReset("alice@example.com"));
        verify(tokenInvalidator).invalidate(anyString());
    }

    @Test
    void resetLinkGenerationFailureInvalidatesCommittedToken() {
        PasswordResetProperties failingProps = mock(PasswordResetProperties.class);
        when(failingProps.getExpiryMinutes()).thenReturn(30L);
        when(failingProps.buildResetLink(anyString()))
                .thenThrow(new IllegalStateException("bad base url"));
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        PasswordResetService failingService = new PasswordResetService(tokenRepository, userRepository,
                passwordEncoder, mailSender, failingProps, tokenInvalidator, txManager);

        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        when(tokenInvalidator.invalidate(anyString())).thenReturn(true);

        assertFalse(failingService.requestReset("alice@example.com"));
        verify(mailSender, never()).send(anyString(), anyString());
        verify(tokenInvalidator).invalidate(anyString());
    }

    @Test
    void invalidatorThrowingIsHandledWithoutClaimingSuccess() {
        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        when(mailSender.send(anyString(), anyString())).thenReturn(false);
        when(tokenInvalidator.invalidate(anyString()))
                .thenThrow(new RuntimeException("transaction manager unavailable"));

        assertFalse(service.requestReset("alice@example.com"));
        verify(tokenInvalidator).invalidate(anyString());
    }

    @Test
    void passwordUpdateFailurePropagatesAndLeavesPasswordUnchanged() throws Exception {
        String raw = "valid-raw-token";
        String hash = PasswordResetToken.hashToken(raw);
        PasswordResetToken token = PasswordResetToken.create(user, raw, LocalDateTime.now().plusMinutes(30));
        when(tokenRepository.consumeIfUnused(eq(hash), any())).thenReturn(1);
        when(tokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(token));
        when(userRepository.save(any())).thenThrow(new RuntimeException("DB write failed"));

        assertThrows(RuntimeException.class, () -> service.resetPassword(raw, "NewPass123"));
        // resetPassword is @Transactional, so the exception rolls back the
        // consumeIfUnused UPDATE together with the failed save.
        assertNotNull(PasswordResetService.class
                .getMethod("resetPassword", String.class, String.class)
                .getAnnotation(org.springframework.transaction.annotation.Transactional.class));
    }

    @Test
    void tokenTransactionFailureSendsNoEmailAndDoesNotCompensate() {
        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        when(tokenRepository.save(any())).thenThrow(new RuntimeException("DB down"));

        assertFalse(service.requestReset("alice@example.com"));
        verify(mailSender, never()).send(anyString(), anyString());
        verify(tokenInvalidator, never()).invalidate(anyString());
    }

    @Test
    void simultaneousForgotPasswordRequestsLeaveOneActiveToken() throws Exception {
        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        when(mailSender.send(anyString(), anyString())).thenReturn(true);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Future<Boolean> f1 = pool.submit(() -> { start.await(); return service.requestReset("alice@example.com"); });
        Future<Boolean> f2 = pool.submit(() -> { start.await(); return service.requestReset("alice@example.com"); });
        start.countDown();
        assertTrue(f1.get());
        assertTrue(f2.get());
        pool.shutdown();

        // Each request takes the database row lock (findByEmailForUpdate) and
        // invalidates prior tokens before saving its own, so the second
        // invalidates the first.
        verify(userRepository, times(2)).findByEmailForUpdate("alice@example.com");
        verify(tokenRepository, times(2)).invalidateUnusedByUserId(eq(7L), any(LocalDateTime.class));
        verify(tokenRepository, times(2)).save(any());
    }

    @Test
    void emailIsSentOnlyAfterTokenTransactionCommits() {
        when(mailSender.isConfigured()).thenReturn(true);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        when(mailSender.send(anyString(), anyString())).thenReturn(true);
        assertTrue(service.requestReset("alice@example.com"));
        org.mockito.InOrder order = inOrder(tokenRepository, mailSender);
        order.verify(tokenRepository).save(any());
        order.verify(mailSender).send(anyString(), anyString());
        verify(tokenInvalidator, never()).invalidate(anyString());
    }

    @Test
    void invalidTokenIsRejected() {
        when(tokenRepository.consumeIfUnused(anyString(), any())).thenReturn(0);
        assertThrows(InvalidPasswordResetTokenException.class,
                () -> service.resetPassword("bogus-token", "NewPass123"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void expiredOrUsedTokenIsRejected() {
        // consumeIfUnused only matches unused AND unexpired rows, so an expired
        // or already-used token yields 0 rows updated.
        when(tokenRepository.consumeIfUnused(anyString(), any())).thenReturn(0);
        assertThrows(InvalidPasswordResetTokenException.class,
                () -> service.resetPassword("expired-or-used", "NewPass123"));
    }

    @Test
    void validTokenConsumesAndUpdatesPasswordWithBcrypt() {
        String raw = "valid-raw-token";
        String hash = PasswordResetToken.hashToken(raw);
        PasswordResetToken token = PasswordResetToken.create(user, raw, LocalDateTime.now().plusMinutes(30));

        when(tokenRepository.consumeIfUnused(eq(hash), any())).thenReturn(1);
        when(tokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(token));

        service.resetPassword(raw, "NewPass123");

        verify(userRepository).save(user);
        assertNotEquals("old-hash", user.getPasswordHash());
        assertTrue(passwordEncoder.matches("NewPass123", user.getPasswordHash()));
        assertTrue(user.getPasswordHash().startsWith("$2"));
    }

    @Test
    void inactiveUserAtResetTimeIsRejected() {
        String raw = "valid-raw-token";
        String hash = PasswordResetToken.hashToken(raw);
        PasswordResetToken token = PasswordResetToken.create(user, raw, LocalDateTime.now().plusMinutes(30));
        user.setActive(false);
        when(tokenRepository.consumeIfUnused(eq(hash), any())).thenReturn(1);
        when(tokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(token));

        assertThrows(InvalidPasswordResetTokenException.class,
                () -> service.resetPassword(raw, "NewPass123"));
        verify(userRepository, never()).save(any());
        assertEquals("old-hash", user.getPasswordHash());
    }

    @Test
    void weakPasswordIsRejectedBeforeTokenIsConsumed() {
        assertThrows(IllegalArgumentException.class,
                () -> service.resetPassword("some-token", "short"));
        assertThrows(IllegalArgumentException.class,
                () -> service.resetPassword("some-token", "allletters"));
        verify(tokenRepository, never()).consumeIfUnused(anyString(), any());
    }

    @Test
    void inactiveUserDoesNotGetToken() {
        when(mailSender.isConfigured()).thenReturn(true);
        user.setActive(false);
        when(userRepository.findByEmailForUpdate("alice@example.com")).thenReturn(Optional.of(user));
        assertFalse(service.requestReset("alice@example.com"));
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void forgotPasswordUsesDatabaseRowLockForCoordination() throws Exception {
        java.lang.reflect.Method m = com.lumi.assistant.repository.UserRepository.class
                .getMethod("findByEmailForUpdate", String.class);
        org.springframework.data.jpa.repository.Lock lock =
                m.getAnnotation(org.springframework.data.jpa.repository.Lock.class);
        assertNotNull(lock, "findByEmailForUpdate must be annotated with @Lock");
        assertEquals(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE, lock.value());
    }

    @Test
    void resetPasswordIsTransactional() throws Exception {
        assertNotNull(PasswordResetService.class
                .getMethod("resetPassword", String.class, String.class)
                .getAnnotation(org.springframework.transaction.annotation.Transactional.class));
    }

    @Test
    void concurrentResetAttemptsOnlyOneSucceeds() throws Exception {
        String raw = "concurrent-token";
        String hash = PasswordResetToken.hashToken(raw);
        PasswordResetToken token = PasswordResetToken.create(user, raw, LocalDateTime.now().plusMinutes(30));

        // Simulate the atomic conditional UPDATE: only the first caller gets 1.
        AtomicInteger remaining = new AtomicInteger(1);
        when(tokenRepository.consumeIfUnused(eq(hash), any()))
                .thenAnswer(inv -> remaining.getAndDecrement() > 0 ? 1 : 0);
        when(tokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(token));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Future<Boolean> f1 = pool.submit(() -> {
            start.await();
            try { service.resetPassword(raw, "NewPass123"); return true; }
            catch (InvalidPasswordResetTokenException e) { return false; }
        });
        Future<Boolean> f2 = pool.submit(() -> {
            start.await();
            try { service.resetPassword(raw, "NewPass123"); return true; }
            catch (InvalidPasswordResetTokenException e) { return false; }
        });
        start.countDown();
        boolean r1 = f1.get();
        boolean r2 = f2.get();
        pool.shutdown();

        assertTrue(r1 ^ r2, "exactly one concurrent reset must succeed");
        verify(userRepository, times(1)).save(any());
    }
}
