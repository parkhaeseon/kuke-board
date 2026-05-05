package kuke.board.common.outboxmessagerelay;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class MessageRelayConstants {
    public static final int SHARD_COUNT = 4; // 임의로 샤드 개수를 4개로 가정. 애플리케이션 마다 적절하게 샤드가 분산되어서 이벤트 전송이 되도록..
}
