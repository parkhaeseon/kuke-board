package kuke.board.articleread.repository;

import kuke.board.common.dataserializer.DataSerializer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.util.function.Function.*;
import static java.util.stream.Collectors.*;

@Repository
@RequiredArgsConstructor
public class ArticleQueryModelRepository {
    private final StringRedisTemplate redisTemplate;

    // article-read::article::{articleId}
    private static final String KEY_FORMAT = "article-read::article::%s";

    public void create(ArticleQueryModel articleQueryModel, Duration ttl) {
        redisTemplate.opsForValue()
                .set(generateKey(articleQueryModel), DataSerializer.serialize(articleQueryModel), ttl); // articleQueryModel를 직렬화해서 저장(json으로 저장됨)
    }

    // 생성할떄만 ttl을 주면됨. 수정때도 전달하면 ttl이 업뎃됨.
    public void update(ArticleQueryModel articleQueryModel) {
        redisTemplate.opsForValue().setIfPresent(generateKey(articleQueryModel), DataSerializer.serialize(articleQueryModel));
        // setIfPresent : key에대해서 데이터가 있을때만 update 함.
        // articleQueryModel를 직렬화해서 저장(json으로 저장됨)
    }

    public void delete(Long articleId) {
        redisTemplate.delete(generateKey(articleId));
    }

    // 데이터 조회 메소드
    // 데이터가 없을수도 있으니까 Optional로
    public Optional<ArticleQueryModel> read(Long articleId) {
        return Optional.ofNullable(
                redisTemplate.opsForValue().get(generateKey(articleId))
        ).map(json->DataSerializer.deserialize(json, ArticleQueryModel.class));
        // redis에서 가져온 데이터 즉, json을 다시 deserialize하여 ArticleQueryModel 클래스로 만듦.
    }

    private String generateKey(ArticleQueryModel articleQueryModel) {
        return generateKey(articleQueryModel.getArticleId());
    }
    private String generateKey(Long articleId) {
        return KEY_FORMAT.formatted(articleId);
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 13분 40초 경
    public Map<Long, ArticleQueryModel> readAll(List<Long> articleIds) {
        List<String> keyList = articleIds.stream().map(this::generateKey).toList();
        // multiGet : List를 전달해서 여러개의 데이터를 한 번에 조회 가능.
        return redisTemplate.opsForValue().multiGet(keyList).stream()
                .filter(Objects::nonNull) // null값은 필터링
                // json을 ArticleQueryModel로 역직렬화
                .map(json -> DataSerializer.deserialize(json, ArticleQueryModel.class))
                .collect(toMap(ArticleQueryModel::getArticleId, identity()));
        //                     Key                              value(데이터 자체)
    }
}
