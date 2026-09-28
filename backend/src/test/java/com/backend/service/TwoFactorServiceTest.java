package com.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.backend.dto.User2FASetupDto;
import com.backend.entity.User;
import com.backend.entity.User2FA;
import com.backend.entity.User2FARecoveryCode;
import com.backend.repository.User2FARecoveryCodeRepository;
import com.backend.repository.User2FARepository;

class TwoFactorServiceTest {
    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private User2FARepository user2FARepository;
    private User2FARecoveryCodeRepository recoveryCodeRepository;
    private PasswordEncoder passwordEncoder;
    private TotpSecretCrypto totpSecretCrypto;
    private TwoFactorService service;
    private User user;

    @BeforeEach
    void setUp() {
        user2FARepository = mock(User2FARepository.class);
        recoveryCodeRepository = mock(User2FARecoveryCodeRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(4);
        totpSecretCrypto = new TotpSecretCrypto(Base64.getEncoder().encodeToString(new byte[32]));
        service = new TwoFactorService(user2FARepository, recoveryCodeRepository, passwordEncoder, totpSecretCrypto);

        user = new User();
        user.setId(42L);
        user.setEmail("admin@example.com");
    }

    @Test
    void createSetupStoresEncryptedSecretAndReturnsOtpauthUri() {
        User2FASetupDto setup = service.createSetup(user);

        assertNotNull(setup.secret());
        assertTrue(setup.secret().chars().allMatch(c -> BASE32_ALPHABET.indexOf(c) >= 0), "secret must be Base32");
        assertTrue(setup.otpauthUri().startsWith("otpauth://totp/"));
        assertTrue(setup.otpauthUri().contains("secret=" + setup.secret()));
        assertTrue(setup.otpauthUri().contains("issuer=I+Love+Shopping"));

        User2FA stored = user.getUser2FA() != null ? user.getUser2FA() : captureSaved();
        assertNotNull(stored);
        assertFalse(stored.isEnabled(), "setup must not enable 2FA until verified");
        assertNotEquals(setup.secret(), stored.getSecretEncrypted(), "secret must not be stored in plaintext");
        assertTrue(totpSecretCrypto.isEncrypted(stored.getSecretEncrypted()));
        assertEquals(setup.secret(), totpSecretCrypto.decrypt(stored.getSecretEncrypted()));
    }

    @Test
    void verifyAcceptsCurrentTotpCodeAndRejectsWrongOrMalformedCodes() {
        User2FASetupDto setup = service.createSetup(user);
        User2FA user2FA = captureSaved();

        String validCode = totp(setup.secret(), Instant.now().getEpochSecond() / 30);
        String wrongCode = validCode.equals("000000") ? "111111" : "000000";

        assertTrue(service.verify(user2FA, validCode));
        assertFalse(service.verify(user2FA, wrongCode));
        assertFalse(service.verify(user2FA, "12345"));
        assertFalse(service.verify(user2FA, "abcdef"));
        assertFalse(service.verify(user2FA, null));
        assertFalse(service.verify(null, validCode));
    }

    @Test
    void verifyToleratesOneTimeStepOfClockDrift() {
        User2FASetupDto setup = service.createSetup(user);
        User2FA user2FA = captureSaved();
        long window = Instant.now().getEpochSecond() / 30;

        assertTrue(service.verify(user2FA, totp(setup.secret(), window - 1)));
        assertTrue(service.verify(user2FA, totp(setup.secret(), window + 1)));
        assertFalse(service.verify(user2FA, totp(setup.secret(), window + 3)));
    }

    @Test
    void recoveryCodesAreHashedAndSingleUse() {
        List<String> codes = service.createRecoveryCodes(user);
        assertEquals(8, codes.size());

        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<List<User2FARecoveryCode>> captor =
                org.mockito.ArgumentCaptor.forClass(List.class);
        verify(recoveryCodeRepository).deleteByUser_Id(42L);
        verify(recoveryCodeRepository).saveAll(captor.capture());
        List<User2FARecoveryCode> stored = captor.getValue();

        for (int index = 0; index < codes.size(); index++) {
            assertNotEquals(codes.get(index), stored.get(index).getCodeHash(), "recovery code must be hashed");
            assertTrue(passwordEncoder.matches(codes.get(index), stored.get(index).getCodeHash()));
        }

        // Simulate a login using the first recovery code with no TOTP configured.
        User2FA emptySetup = new User2FA();
        user.setUser2FA(emptySetup);
        when(recoveryCodeRepository.findByUser_IdAndUsedAtIsNull(42L)).thenReturn(stored);

        assertTrue(service.verifyTotpOrRecoveryCode(user, codes.get(0)));
        assertNotNull(stored.get(0).getUsedAt(), "used recovery code must be marked as consumed");
        verify(recoveryCodeRepository).save(stored.get(0));

        // Once consumed, the repository no longer returns it and the code is rejected.
        when(recoveryCodeRepository.findByUser_IdAndUsedAtIsNull(42L)).thenReturn(stored.subList(1, stored.size()));
        assertFalse(service.verifyTotpOrRecoveryCode(user, codes.get(0)));
        assertFalse(service.verifyTotpOrRecoveryCode(user, "NOT-A-CODE"));
    }

    @Test
    void verifyDoesNotRewriteSecretWhenAlreadyEncrypted() {
        User2FASetupDto setup = service.createSetup(user);
        User2FA user2FA = captureSaved();
        org.mockito.Mockito.clearInvocations(user2FARepository);

        assertTrue(service.verify(user2FA, totp(setup.secret(), Instant.now().getEpochSecond() / 30)));
        verify(user2FARepository, never()).save(any());
    }

    private User2FA captureSaved() {
        org.mockito.ArgumentCaptor<User2FA> captor = org.mockito.ArgumentCaptor.forClass(User2FA.class);
        verify(user2FARepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        return captor.getValue();
    }

    /** Reference RFC 6238 implementation used to produce codes independently of the service under test. */
    private static String totp(String base32Secret, long counter) {
        try {
            byte[] key = decodeBase32(base32Secret);
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(counter).array());
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24)
                    | ((hash[offset + 1] & 0xff) << 16)
                    | ((hash[offset + 2] & 0xff) << 8)
                    | (hash[offset + 3] & 0xff);
            return String.format("%06d", binary % 1_000_000);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static byte[] decodeBase32(String value) {
        String normalized = value.replace("=", "").toUpperCase();
        byte[] output = new byte[normalized.length() * 5 / 8];
        int buffer = 0;
        int bits = 0;
        int index = 0;
        for (char character : normalized.toCharArray()) {
            buffer = (buffer << 5) | BASE32_ALPHABET.indexOf(character);
            bits += 5;
            if (bits >= 8) {
                bits -= 8;
                output[index++] = (byte) ((buffer >> bits) & 0xff);
            }
        }
        return output;
    }
}
