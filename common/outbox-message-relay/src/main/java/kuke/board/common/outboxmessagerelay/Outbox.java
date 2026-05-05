package kuke.board.common.outboxmessagerelay;

import jakarta.persistence.*;
import kuke.board.common.event.EventType;
import lombok.*;

import java.time.LocalDateTime;

@Table(name = "outbox")
@Getter
@Entity
@ToString
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Outbox {
    @Id
    private Long outboxId;
    @Enumerated(EnumType.STRING) // EventType class에 있는 즉, 정의되어있는 enum 값들이 string으로 db에 저장되고 읽을수있음
    private EventType eventType;
    private String payload;
    private Long shardKey; // 비즈니스 로직으로 처리된 데이터 테이블과 outbox 테이블이 동일한 shard에서 처리되어야 단일 트랜잭션으로 처리됨.
    private LocalDateTime createdAt;

    public static Outbox create(Long outboxId, EventType eventType, String payload, Long shardKey) {
        Outbox outbox = new Outbox();
        outbox.outboxId = outboxId;
        outbox.eventType = eventType;
        outbox.payload = payload;
        outbox.shardKey = shardKey;
        outbox.createdAt = LocalDateTime.now();
        return outbox;
    }
}
