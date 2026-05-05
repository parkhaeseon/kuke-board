package kuke.board.hotarticle.service.eventhandler;


import kuke.board.common.event.Event;
import kuke.board.common.event.EventPayload;

// 제네릭으로 이벤트페이로드를 받음
public interface EventHandler<T extends EventPayload> {

    // 이벤트를 받았을 때 처리되는 로직
    void handle(Event<T> event);

    // 이벤트핸들러 구현체가 이 이벤트를 지원하는 확인하는 메소드
    boolean supports(Event<T> event);

    // 이 이벤트가 어떤 article에 대한건지 그 article id를 찾아주는 메소드
    Long findArticleId(Event<T> event);
}
