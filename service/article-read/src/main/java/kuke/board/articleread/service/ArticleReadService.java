package kuke.board.articleread.service;

import kuke.board.articleread.client.ArticleClient;
import kuke.board.articleread.client.CommentClient;
import kuke.board.articleread.client.LikeClient;
import kuke.board.articleread.client.ViewClient;
import kuke.board.articleread.repository.ArticleIdListRepository;
import kuke.board.articleread.repository.ArticleQueryModel;
import kuke.board.articleread.repository.ArticleQueryModelRepository;
import kuke.board.articleread.repository.BoardArticleCountRepository;
import kuke.board.articleread.service.event.handler.EventHandler;
import kuke.board.articleread.service.response.ArticleReadPageResonse;
import kuke.board.articleread.service.response.ArticleReadResponse;
import kuke.board.common.event.Event;
import kuke.board.common.event.EventPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleReadService {
    private final ArticleClient articleClient;
    private final CommentClient commentClient;
    private final LikeClient likeClient;
    private final ViewClient viewClient;
    private final ArticleQueryModelRepository articleQueryModelRepository;

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 10분 40초 경
    private final ArticleIdListRepository articleIdListRepository;
    private final BoardArticleCountRepository boardArticleCountRepository;

    private final List<EventHandler> eventHandlers;

    public void handleEvent(Event<EventPayload> event) {
        for (EventHandler eventHandler : eventHandlers) {
            if(eventHandler.supports(event)) {
                eventHandler.handle(event);
            }
        }
    }

    // 게시글 데이터를 조회하기 위한 메소드
    public ArticleReadResponse read(Long articleId) {
        ArticleQueryModel articleQueryModel = articleQueryModelRepository.read(articleId)
                .or(() -> fetch(articleId)) // 데이터가 없으면 여기 lamda 호출하는데 fetch 메소드를 통해 command 서비스에서 데이터를 가져오도록 구현
                .orElseThrow();
        return ArticleReadResponse.from(
                articleQueryModel,
                viewClient.count(articleId)
                // 조회하는 시점에 실시간으로 viewClient으로 조회수를 가져오도록
                // 하지만, 트래픽이 많으면 조회수서비스로 모든 부하가 전파됨
                // => cache
                // [2025.05.11] 게시글 조회 최적화 구현 - 조회수 캐시
        );
    }

    // 원본 데이터 서버에서 데이터를 가져옴
    private Optional<ArticleQueryModel> fetch(Long articleId) {
        Optional<ArticleQueryModel> articleQueryModelOptional = articleClient.read(articleId) // 게시글을 가져오고
                .map(article -> ArticleQueryModel.create( // 게시글이 있다면, articleQueryModel 생성
                        article,
                        commentClient.count(articleId),
                        likeClient.count(articleId)
                ));
        articleQueryModelOptional
                .ifPresent(articleQueryModel
                        -> articleQueryModelRepository.create(articleQueryModel, Duration.ofDays(1))
                );

        // 원본 서버에서 데이터를 가져올때만 log를 남김.
        log.info("[ArticleQueryModel.fetch] fetch data : articleId = {}, isPresent = {}", articleId, articleQueryModelOptional.isPresent());

        return articleQueryModelOptional;
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 9분 40초 경
    // 페이지 번호 방식
    public ArticleReadPageResonse readAll(Long boardId, Long page, Long pageSize) {
        return ArticleReadPageResonse.of(
                readAll(
                        readAllArticleIds(boardId, page, pageSize)
                ),
                count(boardId)
        );
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 16분 25초 경
    private Long count(Long boardId) {
        Long result = boardArticleCountRepository.read(boardId);

        if(result != null) {
            return result;
        }

        // 만약 redis에 데이터가 없다면(result == null)
        // articleClient에서 원본 데이터를 가져온다.
        // 그리고 가져온 원본 데이터를 boardArticleCountRepository에 적재해준다.
        long count = articleClient.count(boardId);
        boardArticleCountRepository.createOrUpdate(boardId, count);
        return count;
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 13분 20초 경
    private List<ArticleReadResponse> readAll(List<Long> articleIds) {
        // key : articleId, value : ArticleQueryModel
        Map<Long, ArticleQueryModel> articleQueryModelMap = articleQueryModelRepository.readAll(articleIds);

        return articleIds.stream()
                .map(articleId -> articleQueryModelMap.containsKey(articleId) ?
                        articleQueryModelMap.get(articleId) :
                        // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 15분 30초 경
                        // key가 없으면 원본 데이터에서 데이터를 가져옴. 그래도 못가져왔으면 null
                        fetch(articleId).orElse(null))
                .filter(Objects::nonNull)
                // 가져온 articleQueryModel을 ArticleReadResponse로 변환
                .map(articleQueryModel ->
                        ArticleReadResponse.from(
                                articleQueryModel,
                                viewClient.count(articleQueryModel.getArticleId()) // 조회수
                        ))
                .toList();
    }

    private List<Long> readAllArticleIds(Long boardId, Long page, Long pageSize) {
        List<Long> articleIds = articleIdListRepository.readAll(boardId, (page - 1) * pageSize, pageSize);

        // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 11분 40초 경

        // 이 page에 대한 게시글 목록이 Redis에 다 저장되어있다는걸 의미.
        if(pageSize == articleIds.size()) {
            log.info("[ArticleReadService.readAllArticleIds] return redis data");
            return articleIds;
        }

        // redis에 데이터가 없으면 원본 데이터에서 데이터를 가져옴.
        log.info("[ArticleReadService.readAllArticleIds] return orgin data");
        return articleClient.readAll(boardId, page, pageSize).getArticles().stream()
                .map(ArticleClient.ArticleResponse::getArticleId)
                .toList();
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 17분 10초 경
    // 무한 스크롤
    public List<ArticleReadResponse> readAllInfiniteScroll(Long boardId, Long lastArticleId, Long pageSize) {
        return readAll(
                readAllInfiniteScrollArticleIds(boardId,lastArticleId, pageSize)
        );
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 18분 경
    private List<Long> readAllInfiniteScrollArticleIds(Long boardId, Long lastArticleId, Long pageSize) {
        List<Long> articleIds = articleIdListRepository.readAllInfiniteScroll(boardId, lastArticleId, pageSize);
        if(pageSize == articleIds.size()) {
            log.info("[ArticleReadService.readAllInfiniteScrollArticleIds] return redis data");
            return articleIds;
        }

        // redis에 데이터가 없으면 원본 데이터에서 데이터를 가져옴.
        log.info("[ArticleReadService.readAllInfiniteScrollArticleIds] return orgin data");
        return articleClient.readAllInfiniteScroll(boardId, lastArticleId, pageSize).stream()
                .map(ArticleClient.ArticleResponse::getArticleId)
                .toList();
    }
}
