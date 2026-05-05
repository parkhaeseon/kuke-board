package kuke.board.like.repository;

import jakarta.persistence.LockModeType;
import kuke.board.like.entity.ArticleLikeCount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ArticleLikeCountRepository extends JpaRepository<ArticleLikeCount, Long> {

    // 비관적 락 방법 2
    // seelct ... from for update
    @Lock(LockModeType.PESSIMISTIC_WRITE) // 락모드 타입이 PESSIMISTIC_WRITE이라서 쿼리문 뒤에 자동으로 for update가 붙음
    Optional<ArticleLikeCount> findLockedByArticleId(Long articleId);

    // 비관적 락 방법 1
    // 현재 db에 저장된 데이터를 기준으로 +1
    @Query(
            value = "update article_like_count set like_count = like_count + 1 where article_id = :articleId",
            nativeQuery = true
    )
    @Modifying // update 쿼리문 수행하려면 모디파잉 어노테이션 필요
    int increase(@Param("articleId") Long articleId);

    // 비관적 락 방법 1
    // 현재 db에 저장된 데이터를 기준으로 -1
    @Query(
            value = "update article_like_count set like_count = like_count - 1 where article_id = :articleId",
            nativeQuery = true
    )
    @Modifying // update 쿼리문 수행하려면 모디파잉 어노테이션 필요
    int decrease(@Param("articleId") Long articleId);
}
