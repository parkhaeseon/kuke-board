package kuke.board.articleread.client;

// command 서버로 데이터를 요청하기 위한 client class

import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ArticleClient {
    private RestClient restClient;
    @Value("${endpoints.kuke-board-article-service.url}")
    private String articleServiceUrl;

    @PostConstruct
    public void initRestClient() {
        restClient = RestClient.create(articleServiceUrl);
    }

    public Optional<ArticleResponse> read(Long articleId) {
        try {
            ArticleResponse articleResponse = restClient.get()
                    .uri("/v1/articles/{articleId}", articleId)
                    .retrieve()
                    .body(ArticleResponse.class);
            return Optional.of(articleResponse);
        }
        catch (Exception e) {
            log.error("[ArticleClient.resd] articleId = {}", articleId, e);
            return Optional.empty();
        }
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 2분 경
    // 페이지 번호 방식의 메소드
    public ArticlePageResponse readAll(Long boardId, Long page, Long pageSize) {
        try{
            return restClient.get()
                    .uri("/v1/articles?boardId=%s&page=%s&pageSize=%s".formatted(boardId, page, pageSize))
                    .retrieve()
                    .body(ArticlePageResponse.class);
        } catch (Exception e) {
            log.error("[ArticleClient.readAll] boardId = {}, page = {}, pageSize = {}", boardId, page, pageSize, e);
            return ArticlePageResponse.EMPTY;
        }
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 2분 45초 경
    // 무한 스크롤 방식의 메소드
    public List<ArticleResponse> readAllInfiniteScroll(Long boardId, Long lastArticleId, Long pageSize) {
        try {
            return restClient.get()
                    .uri(
                            lastArticleId != null ?
                                    "/v1/articles/infinite-scroll?boardId=%s&lastArticleId=%s&pageSize=%s"
                                            .formatted(boardId, lastArticleId, pageSize) :
                                    "/v1/articles/infinite-scroll?boardId=%s&pageSize=%s"
                                            .formatted(boardId, pageSize)
                    ).retrieve()
                    .body(new ParameterizedTypeReference<List<ArticleResponse>>() {});
        } catch (Exception e) {
            log.error("[ArticleClient.readAllInfiniteScroll] boardId = {}, lastArticleId = {}, pageSize = {}",
                    boardId, lastArticleId, pageSize, e);
            return List.of(); // 빈 List 반환
        }
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 4분 40초 경
    // 게시글 수 반환
    public long count(Long boardId) {
        try {
            return restClient.get()
                    .uri("/v1/articles/boards/{boardId}/count", boardId)
                    .retrieve()
                    .body(Long.class);
        } catch (Exception e) {
            log.error("[ArticleClient.count] boardId = {}", boardId, e);
            return 0;
        }
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러]
    // 게시글 목록도 redis에 저장된게 없으면 원본 데이터 서버 즉, articleService를 호출하여 데이터를 가져오는데 그걸 위한 것.
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ArticlePageResponse {
        private List<ArticleResponse> articles;
        private Long articleCount;

        // 페이징 API 호출이 에러났을 때 아래 반환.
        public static ArticlePageResponse EMPTY = new ArticlePageResponse(List.of(), 0L);
    }

    // ArticleClient가 게시글 서비스에서 가져온 데이터를 담아주는 클래스
    @Getter
    public static class ArticleResponse {
        private Long articleId;
        private String title;
        private String content;
        private Long boardId;
        private Long writerId;
        private LocalDateTime createdAt;
        private LocalDateTime modifiedAt;
    }
}
