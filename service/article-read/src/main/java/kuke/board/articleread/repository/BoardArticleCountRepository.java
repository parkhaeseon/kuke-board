package kuke.board.articleread.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

// [게시글 목록 최적화 전략 구현 - 리포지토리] 강의 약 8분 45초

@Repository
@RequiredArgsConstructor
public class BoardArticleCountRepository {
    // 페이지 번호 방식에서는 게시글 개수도 같이 반환을 해줬음.
    // 게시글 개수를 가져오려면 ArticleService에 요청해야하는데 그걸 방지하기 위해서
    // ArticleReadService가 자체적으로 DB에 가지고 있도록 구현.

    private final StringRedisTemplate redisTemplate;

    // article-read::board-article-count::board::{boardId}
    private static final String KEY_FORMAT = "article-read::board-article-count::board::%s";

    public void createOrUpdate(Long boardId, Long articleCount) {
        redisTemplate.opsForValue().set(generateKey(boardId), String.valueOf(articleCount));
    }

    public Long read(Long boardId) {
        String result = redisTemplate.opsForValue().get(generateKey(boardId));
        return result == null ? 0L : Long.valueOf(result);
    }

    private String generateKey(Long boardId) {
        return KEY_FORMAT.formatted(boardId);
    }
}
