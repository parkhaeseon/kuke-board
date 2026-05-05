package kuke.board.view.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;

// 게시글 조회에 대해서 분산락을 관리
@Repository
@RequiredArgsConstructor
public class ArticleViewDistributedLockRepository {
    private final StringRedisTemplate redisTemplate;

    // key : view::article::{articleId}::user::{userId}::lock
    private static final String KEY_FORMAT = "view::article::%s::user::%s::lock";

    public boolean lock(Long articleId, Long userId, Duration ttl) {
        String key = generateKey(articleId, userId);
        //                                             key, value,    ttl
        return redisTemplate.opsForValue().setIfAbsent(key, "", ttl);
        // 데이터 세팅을 성공한 요청만 true로 반환 -> 게시글 조회수 증가 처리 가능
    }

    private String generateKey(Long articleId, Long userId) {
        return KEY_FORMAT.formatted(articleId, userId);
    }
}