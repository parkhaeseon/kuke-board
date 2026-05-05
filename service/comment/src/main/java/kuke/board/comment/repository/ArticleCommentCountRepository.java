package kuke.board.comment.repository;

import kuke.board.comment.entity.ArticleCommentCount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ArticleCommentCountRepository extends JpaRepository<ArticleCommentCount, Long> {

    // 비관적 락 방법 1
    // 현재 db에 저장된 데이터를 기준으로 +1
    @Query(
            value = "update article_comment_count set comment_count = comment_count + 1 where article_id = :articleId",
            nativeQuery = true
    )
    @Modifying
    // update 쿼리문 수행하려면 모디파잉 어노테이션 필요
    int increase(@Param("articleId") Long articleId);

    // 비관적 락 방법 1
    // 현재 db에 저장된 데이터를 기준으로 -1
    @Query(
            value = "update article_comment_count set comment_count = comment_count - 1 where article_id = :articleId",
            nativeQuery = true
    )
    @Modifying // update 쿼리문 수행하려면 모디파잉 어노테이션 필요
    int decrease(@Param("articleId") Long articleId);
}
