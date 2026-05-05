package kuke.board.hotarticle.consumer;

import kuke.board.common.event.Event;
import kuke.board.common.event.EventPayload;
import kuke.board.common.event.EventType;
import kuke.board.hotarticle.service.HotArticleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class HotArticleEventConsumer {
    private final HotArticleService hotArticleService;

    // consumer
    @KafkaListener(topics = {
            EventType.Topic.KUKE_BOARD_ARTICLE,
            EventType.Topic.KUKE_BOARD_COMMENT,
            EventType.Topic.KUKE_BOARD_LIKE,
            EventType.Topic.KUKE_BOARD_VIEW
    }) // @KafkaListener : topic을 구독해서 이벤트를 처리할 수 있음
    public void listen(String message, Acknowledgment ack) {
        // message가 잘 처리되었다면, ack로 commit을 할 수 있음. kafka에 알려줄수있음.

        // 2025.05.06
        // 데이터 생성하면(test 하위의 DataInitializer.java) hot-article은 consumer로서 잘 수신함.
        // 예시 로그
        // [HotArticleEventConsumer.listen] received message = {"eventId":178039122945994752,"type":"COMMENT_CREATED","payload":{"commentId":178039122707927040,"content":"content","path":null,"articleId":178039122085498880,"writerId":1,"deleted":false,"createdAt":[2025,5,6,16,3,54,673465900],"articleCommentCount":1}}

        log.info("[HotArticleEventConsumer.listen] received message = {}", message);
        Event<EventPayload> event = Event.fromJson(message);

        if(event != null) {
            hotArticleService.handleEvent(event);
        }

        ack.acknowledge(); // acknowledge을 호출해서 이 이벤트가 이 레코드가 처리가 잘 되었다는걸 kafka에  알려주기
    }
}
