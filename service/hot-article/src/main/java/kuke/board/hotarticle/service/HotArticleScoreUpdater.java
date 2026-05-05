package kuke.board.hotarticle.service;

import kuke.board.common.event.Event;
import kuke.board.common.event.EventPayload;
import kuke.board.hotarticle.repository.ArticleCreatedTimeRepository;
import kuke.board.hotarticle.repository.HotArticleListRepository;
import kuke.board.hotarticle.service.eventhandler.EventHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class HotArticleScoreUpdater {

    private final HotArticleListRepository hotArticleListRepository;
    private final HotArticleScoreCalculator hotArticleScoreCalculator;
    private final ArticleCreatedTimeRepository articleCreatedTimeRepository; // 게시글 생성 시간

    private static final long HOT_ARTICLE_COUNT = 10; // 인기글은 최대 10개
    private static final Duration HOT_ARTICLE_TTL = Duration.ofDays(10); // 인기글 저장 기간. 넉넉하게 10일 저장

    public void update(Event<EventPayload> event, EventHandler<EventPayload> eventHandler) {
        // 이벤트핸들러에서 article Id를 먼저 get
        Long articleId = eventHandler.findArticleId(event);
        LocalDateTime createdTime = articleCreatedTimeRepository.read(articleId); // 오늘 자정까지만 ttl을 걸어서 저장

        // 오늘 생성된게 아니라면
        if(!isArticleCreatedToday(createdTime)) {
            return;
        }

        eventHandler.handle(event); // 이벤트핸들러에서 repository에 데이터를 넣어줄거임

        // 인기글 목록에서 score 업데이트
        long score = hotArticleScoreCalculator.calculate(articleId);
        hotArticleListRepository.add(
                articleId,
                createdTime, // 게시글 생성 시간
                score,
                HOT_ARTICLE_COUNT,
                HOT_ARTICLE_TTL
        );
    }

    private boolean isArticleCreatedToday(LocalDateTime createdTime) {
        // createdTime가 null이 아니고 createdTime가 오늘 날짜랑 동일한지
        return createdTime != null && createdTime.toLocalDate().equals(LocalDate.now());
        //                                      위에를 toLocalTime()으로 해서 TEST에서 계속 실패했었음. HotArticleScoreUpdaterTest.java updateTest()
    }


}
