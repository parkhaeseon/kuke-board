package kuke.board.common.outboxmessagerelay;

import kuke.board.common.event.Event;
import kuke.board.common.event.EventPayload;
import kuke.board.common.event.EventType;
import kuke.board.common.snowflake.Snowflake;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxEventPublisher {
    private final Snowflake outboxIdSnowflake = new Snowflake();
    private final Snowflake eventIdSnowflake = new Snowflake();
    private final ApplicationEventPublisher applicationEventPublisher; // 이걸로 발행하면, 이따가 다른데인 messagerelay에서 수신해서 처리할거임


    public void publish(EventType type, EventPayload payload, Long shardKey) {
        // ex) 아티클서비스에서는 이 모듈(마이크로서비스)을 가져와서 아티클 서비스는 outboxEventPublisher를 통해 이벤트를 발행
        // 마이크로서비스는 애플리케이션을 여러 개의 작은 서비스로 분할하여 각 서비스가 독립적으로 작동하고, API를 통해 서로 통신하는 아키텍처 방식

        // 각 모듈들은 outboxEventPublisher로 같은 트랜잭션 내에서 이벤트만 발행하면 메시지 릴레이가 자동으로 동작하게 됨.

        /**
         * articleId = 10, shardkey == articleId
         * 10 % 4 = 물리적 샤드 2
         */
        Outbox outbox = Outbox.create(
                outboxIdSnowflake.nextId(),
                type,
                Event.of(
                        eventIdSnowflake.nextId(), type, payload
                ).toJson(),
                shardKey % MessageRelayConstants.SHARD_COUNT // 4의 나머지로 저장. 동일한 shard로 라우팅.
        );

        applicationEventPublisher.publishEvent(OutboxEvent.of(outbox));
    }

}
