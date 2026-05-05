package kuke.board.common.outboxmessagerelay;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageRelay {
    private final OutboxRepository outboxRepository;
    private final MessageRelayCoordinator messageRelayCoordinator; // 살아있는 애플리케이션이 떠있는지 확인할 수있고, 자기한테 이제 샤드가 몇개나 할당되는지 얘가 반환해줌.
    private final KafkaTemplate<String, String> messageRelayKafkaTemplate;

    // 트랜잭션에 대한 이벤트를 받을수있음
    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void createOutbox(OutboxEvent outboxEvent) {
        log.info("[MessageRelay.createOutbox] outboxEvent: {}", outboxEvent);

        // 커밋 전이니까 데이터에 대한 비즈니스 로직이 처리되고,
        // 트랜잭션으로 단일하게 묶인거니
        // outbox 테이블에 대한 삽입(insert)도 동일한 단일 트랜잭션으로 처리됨.
        outboxRepository.save(outboxEvent.getOutbox());
    }

    @Async("messageRelayPublishEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishEvent(OutboxEvent outboxEvent) {
        // 트랜잭션이 commit된 이후에는 비동기로 kafka에 이벤트를 전송
        publishEvent(outboxEvent.getOutbox());
    }

    // 카프카로 전송
    private void publishEvent(Outbox outbox) {
        try {
            messageRelayKafkaTemplate.send(
                    outbox.getEventType().getTopic(),

                    // 카프카에 전송하는 그런 key. 동일한 카프카 파티션으로 전송 -> 순서가 보장
                    // outbox가 동일한 shardkey에 대해서는 카프카에서 동일한 순서대로 전송된다는걸 알수있음.
                    String.valueOf(outbox.getShardKey()),

                    outbox.getPayload()
            ).get(1, TimeUnit.SECONDS); // get하면 결과를 기다릴 수 있음.

            // 전송이 완료되었으면 outbox테이블에서 행(레코드) 제거
            outboxRepository.delete(outbox);

        } catch (Exception e) {
            log.error("[MessageRelay.publishEvent] outbox = {}", outbox, e);
        }
    }

    // 10초 동안 전송 안 된 이벤트들을 주기적으로 폴링해서 보내줄것임.
    @Scheduled(
            fixedDelay = 10, // 10초마다 수행
            initialDelay = 5, // 최초실행시 5초동안 딜레이
            timeUnit = TimeUnit.SECONDS, // 단위는 초단위
            scheduler = "messageRelayPublicPendingEventExecutor" // 스레드 설정
    )
    public void publishPendingEvent() {
        // 코디네이터한테 자기가 할당된 샤드 목록을 가져옴.
        AssignedShard assignedShard = messageRelayCoordinator.assignedShard(); // 애플리케이션 개수만큼 샤드를 균등하게 할당.
        log.info("[MessageRelay.publishPendingEvent] assignedShard size = {}", assignedShard.getShards().size());

        // 할당된 샤드에 대해서 DB에 주기적으로 폴링하면서 카프카에 전송해주면 됨.

        for(Long shard : assignedShard.getShards()) {
            // 10초 동안 전송이 안 된, 아직 데이터베이스에 남은 outbox 데이터 조회
            List<Outbox> outboxes = outboxRepository.findAllByShardKeyAndCreatedAtLessThanEqualOrderByCreatedAtAsc(
                    shard,
                    LocalDateTime.now().minusSeconds(10),
                    Pageable.ofSize(100) // 한번조회할때 100개씩만 조회
            );

            for(Outbox outbox : outboxes) {
                publishEvent(outbox);
            }
        }

        /**
         * 각 모듈 application 실행하면 각 console창에서
         * 쿼리문 log가 뜨는데, 이 함수가 주기적으로 폴링해가는거임.
         * 10초마다 4개의 샤드에 폴링해서 미전송 이벤트 조회해서 카프카에 전송.
         *
         * 2025-05-06T14:30:01.471+09:00  INFO 23568 --- [kuke-board-article-service] [pool-2-thread-1] k.b.c.outboxmessagerelay.MessageRelay    : [MessageRelay.publishPendingEvent] assignedShard size = 4
         *
         * [2025.05.06] [Transactional Outbox 테스트] 강의 약 20초
         * 위의 shard가 4개로 나오는 이유는 하나만 띄워서 그럼.
         *
         * 뛰워져있는 local 서버 마우스 오른쪽 -> Edit Configuration -> Modify option -> Allow multiple instances
         * 위의 기능 활성화하면(클릭하면 자동활성화), intellij에서 애플리케이션을 하나 똑같을걸 여러개 띄울수있음.
         * 단, application.yml에서 포트 임의로 바꿔야함.. ArticleServie 기준 9000이 아니라 9100으로 정도.
         * assignedShard size = 2로 바뀜..
         */
    }
}
