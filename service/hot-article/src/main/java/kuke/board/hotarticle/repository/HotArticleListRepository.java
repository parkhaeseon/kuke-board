package kuke.board.hotarticle.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.StringRedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

// 인기글은 redis에 저장
@Slf4j
@Repository
@RequiredArgsConstructor
public class HotArticleListRepository {
    private final StringRedisTemplate redisTemplate;

    // sortedSet으로 하나의 key에 여러개의 게시글ID와 점수(스코어)를 저장. <- 이거에 대한 KEY
    // hot-article::list::{yyyyMMdd}
    private static final String KEY_FORMAT = "hot-article::list:%s";

    // 시간 정보를 문자열로 반환하기 위한 데이터타입포매터
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    // 데이터를 저장하는 메소드                                                       ttl은 최근 7일
    // add 메소드는 인기글을 실시간으로 만듦
    public void add(Long articleId, LocalDateTime time, Long score, Long limit, Duration ttl) {
        // [인기글 Consumer 구현 - 설정 및 인기글 리포지토리] 강의 中 10분 20초?
        // executePipelined : 네트워크 통신 이제 Redis 쪽으로 한 번만 연결하면서 여러개 연산을 한번에 수행할 수 있음.
        /**
         * redisTemplate.executePipelined은 Spring Data Redis의 RedisTemplate에서 제공하는 메서드로, Redis 파이프라이닝을 지원합니다.
         * Redis 파이프라이닝은 Redis 서버에 여러 명령을 한번에 묶어서 보내 성능을 향상시키는 기술입니다.
         * executePipelined 메서드를 사용하면, Redis 서버에 여러 명령을 한번에 보내고, 응답을 받지 않고 다음 명령을 실행할 수 있습니다.
         */
        redisTemplate.executePipelined((RedisCallback<?>) action -> {
            // 람다식에서 action을 파라미터로 전달받는데 이거를 StrignRedisConnection으로 캐스팅
            StringRedisConnection conn = (StringRedisConnection) action; // 이걸 이용해서 redis와 통신
            String key = generateKey(time);
            // zSet, sortedSet
            conn.zAdd(key, score, String.valueOf(articleId));
            conn.zRemRange(key, 0, - limit - 1); // 상위 10개글만 남도록 update. 이때, z 리무브 레인지 사용.
            conn.expire(key, ttl.toSeconds()); // 만료시간
            return null;
        });
    }

    // key 생성
    private String generateKey(LocalDateTime time) {
        return generateKey(TIME_FORMATTER.format(time));
    }

    private String generateKey(String dateStr) {
        return KEY_FORMAT.formatted(dateStr);
    }

    public List<Long> readAll(String dateStr) {
        return redisTemplate.opsForZSet() // sorted set에서 조회
                // 역순으로 정렬된 상태에서 점수랑 같이 조회
                // 0과 -1은 처음부터 끝까지 조회하겠다는 의미
                .reverseRangeWithScores(generateKey(dateStr), 0, -1)
                .stream()
                .peek(stringTypedTuple
                        -> log.info("[HotArticleListRepository.readAll] articleId = {}, score = {}",
                        stringTypedTuple.getValue(), stringTypedTuple.getScore())) // Value는 articleId
                // [인기글 Consumer 구현 - 설정 및 인기글 리포지토리] 강의 中 17분 2초
                .map(ZSetOperations.TypedTuple::getValue) // 실제로는 value인 articleId만 반환할거임.
                .map(Long::valueOf) // Long 타입으로 변환
                .toList();

        /**
         * 2025.05.06 [인기글 Producer&Consumer 테스트] 강의 약 14분
         * hot-article의 HotArticleApiTest.java에서 readAllTest() 수행하면 여기 호출됨.
         *
         * [HotArticleListRepository.readAll] articleId = 178039172459089920, score = 118.0
         * [HotArticleListRepository.readAll] articleId = 178039122085498880, score = 118.0
         * [HotArticleListRepository.readAll] articleId = 178039098081497088, score = 118.0
         * [HotArticleListRepository.readAll] articleId = 178038989063147520, score = 118.0
         * [HotArticleListRepository.readAll] articleId = 178038872708960256, score = 118.0
         * [HotArticleListRepository.readAll] articleId = 178039081518190592, score = 116.0
         * [HotArticleListRepository.readAll] articleId = 178039222778155008, score = 114.0
         * [HotArticleListRepository.readAll] articleId = 178039158869544960, score = 114.0
         * [HotArticleListRepository.readAll] articleId = 178039214616039424, score = 112.0
         * [HotArticleListRepository.readAll] articleId = 178039136002199552, score = 112.0
         */
    }

    // [인기글 Consumer 구현 - 이벤트 데이터 리포지토리] 강의 中 15초
    // 게시글이 실제로 작성자가 삭제하면, 핫아티클리스트에서도 삭제되어야 함.
    public void remove(Long articleId, LocalDateTime time) {
        redisTemplate.opsForZSet().remove(generateKey(time), String.valueOf(articleId));
    }
}
