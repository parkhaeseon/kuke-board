package kuke.board.hotarticle.client;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;

// 게시글 원본 정보
@Slf4j
@Component
@RequiredArgsConstructor
public class ArticleClient {
    private RestClient restClient;

    @Value("${endpoints.kuke-board-article-service.url}") // yml 파일에서 주입 받음.
    private String articleServiceUrl;

    // Bean이 생성될 때 초기화해줄거임.
    @PostConstruct
    void initRestClient() {
        restClient = RestClient.create(articleServiceUrl);
    }

    // 게시글 조회
    public ArticleResponse read(Long articleId) {
        try {
            return restClient.get()
                    .uri("/v1/articles/{articleId}", articleId)
                    .retrieve()
                    .body(ArticleResponse.class);
        } catch (Exception e) {
            log.error("[ArticleClient.read] articleId = {}", articleId, e);
        }
        return null;
    }

    // 응답 클래스
    @Getter
    public static class ArticleResponse {
        // 필드는 다 반환하는게 중요한게 아니라서 몇 개만 선언,작성,반환
        private Long articleId;
        private String title;
        private LocalDateTime createdAt;
    }
}
