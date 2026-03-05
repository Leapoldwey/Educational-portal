package org.example.authservice.repository;

import org.example.authservice.entity.UserToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface UserTokenRepository extends JpaRepository<UserToken, UUID> {
    Optional<UserToken> findByTokenHashAndTypeAndUsedFalse(String tokenHash, String type);

    @Modifying
    @Query("delete from UserToken t where t.used = true")
    int deleteUsedToken();

    @Modifying
    @Query("delete from UserToken t where t.expiresAt < :threshold")
    int deleteExpiredToken(@Param("threshold")LocalDateTime threshold);
}
