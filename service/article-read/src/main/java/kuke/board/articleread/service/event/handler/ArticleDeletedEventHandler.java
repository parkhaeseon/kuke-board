package kuke.board.articleread.service.event.handler;

import kuke.board.articleread.repository.ArticleIdListRepository;
import kuke.board.articleread.repository.ArticleQueryModelRepository;
import kuke.board.articleread.repository.BoardArticleCountRepository;
import kuke.board.common.event.Event;
import kuke.board.common.event.EventType;
import kuke.board.common.event.payload.ArticleDeletedEventPayload;
import kuke.board.common.event.payload.ArticleUpdatedEventPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ArticleDeletedEventHandler implements EventHandler<ArticleDeletedEventPayload> {

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 6분 20초 경
    private final ArticleIdListRepository articleIdListRepository; // 게시글 목록 저장
    private final BoardArticleCountRepository boardArticleCountRepository; // 게시글 수 저장

    private final ArticleQueryModelRepository articleQueryModelRepository;

    @Override
    public void handle(Event<ArticleDeletedEventPayload> event) {
        ArticleDeletedEventPayload payload = event.getPayload();

        /**
         * 아래 순서 중요함.
         * 만약에 아래 순서라고 가정.
         * articleQueryModelRepository.delete(payload.getArticleId());
         * // → 이 시점에 사용자는 게시글 목록을 조회할 수 있음.
         *
         * // 근데 아래 실행 전에는 게시글 목록은 조회가 가능하니, 글을 선택하고 들어가면 삭제된 게시글이라고 에러가 뜰수있음.
         * // 즉, 게시글 목록을 선택해서 들어갔는데 게시글 조회가 안되는 상황.
         * // 물론 찰나의 순간임.
         * // 그래서 게시글 목록(articleIdListRepository)에서 먼저 삭제해서 진입점을 막아줘야함.
         * // 생성(ArticleCreatedEventHandler)에서도 동일함.
         * articleIdListRepository.delete(payload.getBoardId(), payload.getArticleId());
         */

        // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 6분 30초 경
        articleIdListRepository.delete(payload.getBoardId(), payload.getArticleId());

        articleQueryModelRepository.delete(payload.getArticleId());

        // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 6분 30초 경
        boardArticleCountRepository.createOrUpdate(payload.getBoardId(), payload.getBoardArticleCount());
    }

    @Override
    public boolean supports(Event<ArticleDeletedEventPayload> event) {
        return EventType.ARTICLE_DELETED == event.getType();
    }
}
