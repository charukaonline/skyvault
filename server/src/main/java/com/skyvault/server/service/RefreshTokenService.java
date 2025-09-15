package com.skyvault.server.service;

import com.skyvault.server.model.RefreshToken;
import com.skyvault.server.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;

    // 7 days in seconds by default
    @Value("${jwt.refreshExpirationSeconds:604800}")
    private long refreshExpirationSeconds;

    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshToken createRefreshToken(String userId) {
        byte[] random = new byte[64];
        secureRandom.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);

        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(refreshExpirationSeconds);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(token);
        refreshToken.setUserId(userId);
        refreshToken.setCreatedAt(now);
        refreshToken.setExpiresAt(expiresAt);

        return refreshTokenRepository.save(refreshToken);
    }

    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

    public boolean isExpired(RefreshToken refreshToken) {
        return refreshToken.getExpiresAt().isBefore(Instant.now());
    }

    public void deleteByToken(String token) {
        refreshTokenRepository.deleteByToken(token);
    }

    public void deleteAllForUser(String userId) {
        refreshTokenRepository.deleteAllByUserId(userId);
    }
}
