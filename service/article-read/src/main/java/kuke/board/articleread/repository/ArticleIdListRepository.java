package kuke.board.articleread.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.Limit;
import org.springframework.data.redis.connection.StringRedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

// [게시글 목록 최적화 전략 구현 - 리포지토리] 강의
// Redis에 게시글 Id만 따로 sorted set에 저장
@Repository
@RequiredArgsConstructor
public class ArticleIdListRepository {
    private final StringRedisTemplate redisTemplate;

    // article-read::board::{boardId}::article-list
    private static final String KEY_FORMAT = "article-read::board::%s::article-list";

    public void add(Long boardId, Long articleId, Long limit) {
        redisTemplate.executePipelined((RedisCallback<?>) action -> {
            StringRedisConnection conn = (StringRedisConnection) action;
            String key = generateKey(boardId);
            // String : key, double : score, String : value
            // score가 double값임. long에서 double로 변환하면 data가 유실될수도있음.
            // 동일한 score이면 value가 정렬된 상태임.
            conn.zAdd(key, 0, toPaddedString(articleId));
            conn.zRemRange(key, 0, -limit - 1); // 상위 limit개만 유지
            return null;
        });
    }

    public void delete(Long boardId, Long articleId) {
        redisTemplate.opsForZSet().remove(generateKey(boardId), toPaddedString(articleId));
    }

    // 게시글 목록 조회(페이지 번호 방식)
    public List<Long> readAll(Long boardId, Long offset, Long limit) {
        return redisTemplate.opsForZSet()
                // reverseRange : 정렬된 상태로 조회 가능
                //                                  start        end
                .reverseRange(generateKey(boardId), offset, offset + limit - 1)
                .stream().map(Long::valueOf).toList();
    }

    // [게시글 목록 최적화 전략 구현 - 리포지토리] 강의 약 8분 10초
    // 게시글 목록 조회(무한 스크롤 페이징 방식)
    public List<Long> readAllInfiniteScroll(Long boardId, Long lastArticleId, Long limit) {
        return redisTemplate.opsForZSet().reverseRangeByLex(
                generateKey(boardId),
                // sample : 6 5 4 3 2 1
                // if limit == 3 → lastArticleId = 4
                //                                   → exclusive(제외)
                //                                   ☞ 3 2 1 출력
                lastArticleId == null ?
                        Range.unbounded() :
                        Range.leftUnbounded(Range.Bound.exclusive(toPaddedString(lastArticleId))),
                Limit.limit().count(limit.intValue())
        ).stream().map(Long::valueOf).toList();
    }

    // long값으로 받은 파라미터를 고정된 자릿수의 문자열로 바꿔줄거임.
    private String toPaddedString(Long articleId) {
        return "%019d".formatted(articleId);
        // 1234 → 0000000000000001234
    }

    private String generateKey(Long boardId) {
        return KEY_FORMAT.formatted(boardId);
    }
}
