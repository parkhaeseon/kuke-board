package kuke.board.common.event;

import kuke.board.common.dataserializer.DataSerializer;
import kuke.board.common.event.payload.ArticleCreatedEventPayload;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class EventTest {

    // 직렬화, 역직렬화 TEST
    @Test
    void serde() {
        // given
        // PayLoad 임의 생성
        ArticleCreatedEventPayload payload = ArticleCreatedEventPayload.builder()
                .articleId(1L)
                .title("title")
                .content("content")
                .boardId(1L)
                .writerId(1L)
                .createdAt(LocalDateTime.now())
                .modifiedAt(LocalDateTime.now())
                .boardArticleCount(23L)
                .build();
        System.out.println("[최초] payload: " + payload);
        
        // 이벤트 생성
        Event<EventPayload> event = Event.of(
                1234L,
                EventType.ARTICLE_CREATED,
                payload
        );
        System.out.println("Event: " + event);

        String json = event.toJson();
        System.out.println("[json으로 변환] JSON: " + json);

        // when
        // 결과 클래스 생성
        Event<EventPayload> result = Event.fromJson(json); // json을 객체로 변환

        // then
        System.out.println("[json을 결과 객체로 변환] Result: " + result);
        assertThat(result.getEventId()).isEqualTo(event.getEventId());
        assertThat(result.getType()).isEqualTo(event.getType());
        assertThat(result.getPayload()).isInstanceOf(payload.getClass());

        ArticleCreatedEventPayload resultPayload = (ArticleCreatedEventPayload) result.getPayload(); // 캐스팅
        System.out.println("[결과 객체를 타입 변환] ResultPayload: " + resultPayload);
        assertThat(resultPayload.getArticleId()).isEqualTo(payload.getArticleId());
        assertThat(resultPayload.getTitle()).isEqualTo(payload.getTitle());
        assertThat(resultPayload.getCreatedAt()).isEqualTo(payload.getCreatedAt());

        /**
         * 출력 결과
         * [최초] payload: kuke.board.common.event.payload.ArticleCreatedEventPayload@4bd31064
         * Event: kuke.board.common.event.Event@68702e03
         * [json으로 변환] JSON: {"eventId":1234,"type":"ARTICLE_CREATED","payload":{"articleId":1,"title":"title","content":"content","boardId":1,"writerId":1,"createdAt":[2025,5,3,19,11,1,658301500],"modifiedAt":[2025,5,3,19,11,1,658301500],"boardArticleCount":23}}
         * [json을 결과 객체로 변환] Result: kuke.board.common.event.Event@61078690
         * [결과 객체를 타입 변환] ResultPayload: kuke.board.common.event.payload.ArticleCreatedEventPayload@514eedd8
         */
    }
}