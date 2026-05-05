package kuke.board.articleread.service.event.handler;

import kuke.board.articleread.repository.ArticleIdListRepository;
import kuke.board.articleread.repository.ArticleQueryModel;
import kuke.board.articleread.repository.ArticleQueryModelRepository;
import kuke.board.articleread.repository.BoardArticleCountRepository;
import kuke.board.common.event.Event;
import kuke.board.common.event.EventType;
import kuke.board.common.event.payload.ArticleCreatedEventPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class ArticleCreatedEventHandler implements EventHandler<ArticleCreatedEventPayload> {

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 5분 30초 경
    private final ArticleIdListRepository articleIdListRepository; // 게시글 목록 저장
    private final BoardArticleCountRepository boardArticleCountRepository; // 게시글 수 저장

    private final ArticleQueryModelRepository articleQueryModelRepository;

    @Override
    public void handle(Event<ArticleCreatedEventPayload> event) {
        ArticleCreatedEventPayload payload = event.getPayload();
        articleQueryModelRepository.create(
                ArticleQueryModel.create(payload),
                Duration.ofDays(1)
        );

        /**
         * // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 8분 경
         * 사용자가 조회할때 게시글 목록에는 노출되고, 막상 클릭해서 들어가는데 게시글이 조회되지 않는 상황(아티클쿼리모델에 생성되지 않은 상황)이 
         * 발생할 수 있음.
         */

        // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 5분 40초 경
        articleIdListRepository.add(payload.getBoardId(), payload.getArticleId(), 1000L); // 최신 게시글 저장
        boardArticleCountRepository.createOrUpdate(payload.getBoardId(), payload.getBoardArticleCount()); // 게시글 수 업데이트
    }

    @Override
    public boolean supports(Event<ArticleCreatedEventPayload> event) {
        return EventType.ARTICLE_CREATED == event.getType();
    }
}
