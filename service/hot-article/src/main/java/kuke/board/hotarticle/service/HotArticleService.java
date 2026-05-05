package kuke.board.hotarticle.service;

import kuke.board.common.event.Event;
import kuke.board.common.event.EventPayload;
import kuke.board.common.event.EventType;
import kuke.board.hotarticle.client.ArticleClient;
import kuke.board.hotarticle.repository.HotArticleListRepository;
import kuke.board.hotarticle.service.eventhandler.EventHandler;
import kuke.board.hotarticle.service.response.HotArticleResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class HotArticleService {

    // 핫 아티클 리포지토리는 게시글ID만 저장하니, 그 게시글에 대한 원본 정보도 필요
    
    private final ArticleClient articleClient; // 게시글 원본 정보

    // List로 선언하면 이벤트핸들러 구현체들이 모두 주입됨.
    private final List<EventHandler> eventHandlers;

    private final HotArticleScoreUpdater hotArticleScoreUpdater;
    private final HotArticleListRepository hotArticleListRepository;

    // 인기글 처리하는 그 이벤트를 통해서 인기글 점수 계산해서 hotArticleListRepository에 인기글 ID를 저장
    public void handleEvent(Event<EventPayload> event) {
        // 인기글 서비스는 Consumer이기 때문에 이벤트를 카프카로 전달받을 것임.

        // 이벤트에 대응하는 이벤트 핸들러를 먼저 찾아줌.
        EventHandler<EventPayload> eventHandler = findEventHandler(event);
        if (eventHandler == null) {
            return;
        }

        // 이 이벤트가 "게시글 생성" 또는 "게시글 삭제" 이벤트인지 검사
        if(isArticleCreatedOrDeleted(event)) {
            eventHandler.handle(event);
        }
        else {
            // 생성 또는 삭제 이벤트가 아니라면, 점수(score)를 업데이트.
            hotArticleScoreUpdater.update(event, eventHandler);
        }
    }

    // [인기글 Consumer 구현 - 이벤트핸들러 및 서비스 레이어] 약 6분
    private EventHandler<EventPayload> findEventHandler(Event<EventPayload> event) {
        /**
         * 위의 private final List<EventHandler> eventHandlers;에서 이벤트 핸들러는 list로 주입받고 있음.
         * stream으로 돌면서 이벤트핸들러가 전달받은 이벤트를 지원하는건지 filter
         */
        return eventHandlers.stream()
                .filter(eventHandler -> eventHandler.supports(event))
                .findAny()
                .orElse(null);
    }

    private boolean isArticleCreatedOrDeleted(Event<EventPayload> event) {
        return EventType.ARTICLE_CREATED == event.getType()
                || EventType.ARTICLE_DELETED == event.getType();
    }

    // [인기글 Consumer 구현 - 이벤트핸들러 및 서비스 레이어] 약 25분
    public List<HotArticleResponse> readAll(String dateStr) {
        // yyyyMMdd
        return hotArticleListRepository.readAll(dateStr).stream()
                .map(articleClient::read)
                .filter(Objects::nonNull)
                .map(HotArticleResponse::from)
                .toList();
    }
}
