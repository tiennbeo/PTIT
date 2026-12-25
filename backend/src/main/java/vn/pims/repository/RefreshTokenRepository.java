package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.RefreshToken;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    @Query("select t from RefreshToken t where t.tokenHash = :hash and t.expiresAt > :now")
    Optional<RefreshToken> findValid(@Param("hash") String hash, @Param("now") OffsetDateTime now);

    /** Xóa theo id và trả số dòng; dùng để mỗi refresh token chỉ được đổi một lần. */
    @Modifying(flushAutomatically = true)
    @Query("delete from RefreshToken t where t.id = :id")
    int consume(@Param("id") Long id);

    @Modifying(flushAutomatically = true)
    @Query("delete from RefreshToken t where t.tokenHash = :hash")
    int deleteByHash(@Param("hash") String hash);

    @Modifying(flushAutomatically = true)
    @Query("delete from RefreshToken t where t.userId = :user")
    int deleteByUser(@Param("user") Long userId);

    @Modifying(flushAutomatically = true)
    @Query("delete from RefreshToken t where t.expiresAt < :now")
    int deleteExpired(@Param("now") OffsetDateTime now);
}
