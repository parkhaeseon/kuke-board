package kuke.board.hotarticle.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Repository
@RequiredArgsConstructor
public class ArticleCreatedTimeRepository {

    /**
     * // [인기글 Consumer 구현 - 이벤트 데이터 리포지토리] 강의 中 10분 50초?
     * 좋아요나 인기글 선정하는게 오늘 생성된 게시글만 해야함.
     * 예를 들어서, 좋아요 이벤트가 왔는데 이 이벤트에 대한 게시글이 오늘 게시글인지 확인하려면,
     * 게시글 서비스 조회가 필요합니다.
     * 하지만, 게시글 생성 시간을 저장하고 있으면, 오늘 게시글인지 게시글 서비스를 호출하지 않아도 바로 알 수 있음.
     * 그래서, 생성 시간도 관리하는 것임.
     */

    private final StringRedisTemplate redisTemplate;

    // hot-article::article::{articleId}::created-time
    private static final String KEY_FORMAT = "hot-article::article::%s::created-time";

    public void createOrUpdate(Long articleId, LocalDateTime createdAt, Duration ttl) {
        redisTemplate.opsForValue().set(
                generateKey(articleId),
                String.valueOf(createdAt.toInstant(ZoneOffset.UTC).toEpochMilli()), // StringRedis 템플릿이라서 문자열로 저장할 수 있음.
                ttl
        );
    }

    public void delete(Long articleId) {
        redisTemplate.delete(generateKey(articleId));
    }

    // https://gngsn.tistory.com/209
    public LocalDateTime read(Long articleId) {
        String result = redisTemplate.opsForValue().get(generateKey(articleId));
        if(result == null) return null;
        return LocalDateTime.ofInstant(
                Instant.ofEpochMilli(Long.valueOf(result)), ZoneOffset.UTC
        );
    }

    private String generateKey(Long articleId) {
        return KEY_FORMAT.formatted(articleId);
    }
}
