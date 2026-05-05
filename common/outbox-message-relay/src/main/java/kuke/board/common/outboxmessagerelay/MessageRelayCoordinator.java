package kuke.board.common.outboxmessagerelay;

// assigned shard가 메세지 릴레이 코디네이터를 통해서 만들어질거임
// 살아있는 애플리케이션들을 추적하고 관리

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.StringRedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class MessageRelayCoordinator {
    private final StringRedisTemplate redisTemplate;

    @Value("${spring.application.name}")
    private String applicationName; // redis sorted set에 대한 key를 생성할 때 활용
    // 각 service의 application.yml에 보면 spring:application:name이 있음. 참고.

    /**
     * 각 서비스 별로 독립적인 애플리케이션 name을 가지고 있음.
     * 이 모듈을 각 마이크로 서비스에 독립적으로 붙였을 때
     * 코디네이터가 독립적인 key로 동작하도록 설정하기 위해 
     * 애플리케이션 name을 key 파라미터로 활용
     */

    // 현재 실행된 애플리케이션 id
    private final String APP_ID = UUID.randomUUID().toString();

    private final int PING_INTERVAL_SECONDS = 3;
    private final int PING_FAILURE_THRESHOLD = 3; // Ping을 3번 쏘고, 3번 다 실패하면 애플리케이션이 죽었다고 판단.

    public AssignedShard assignedShard() {
        return AssignedShard.of(APP_ID, findAppIds(), MessageRelayConstants.SHARD_COUNT);
    }

    private List<String> findAppIds() {
        return redisTemplate.opsForZSet().reverseRange(generateKey(), 0, -1).stream()
                .sorted() // String(appid) 정렬. 살아있는 application들은 동일한 순서를 유지
                .toList();
    }

    @Scheduled(fixedDelay = PING_INTERVAL_SECONDS, timeUnit = TimeUnit.SECONDS)
    public void ping() {
        // redis에 한 번의 통신으로 여러개의 연산을 한번에 전송할수있음
        redisTemplate.executePipelined((RedisCallback<?>) action -> {
            StringRedisConnection conn = (StringRedisConnection) action; // RedisConnection은 StringRedisConnection으로 캐스팅 가능
            String key = generateKey();
            conn.zAdd(key, Instant.now().toEpochMilli(), APP_ID); // score는 현재시간을 밀리초로 전달

            // 애플리케이션이 죽었다고 판단할 경우 sorted set에서 삭제
            conn.zRemRangeByScore(
                    key,
                    Double.NEGATIVE_INFINITY,
                    Instant.now().minusSeconds(PING_FAILURE_THRESHOLD * PING_INTERVAL_SECONDS).toEpochMilli()
            ); // 9초가 지난 애플리케이션들은 제거
            return null;
        });
    }

    @PreDestroy
    public void leave() {
        // 애플리케이션이 종료될 때는 자기가 죽었다고 바로 알려줄수있음.
        redisTemplate.opsForZSet().remove(generateKey(), APP_ID);
    }

    private String generateKey() {
        return "message-relay-coordinator::app-list::%s".formatted(applicationName);
    }
}