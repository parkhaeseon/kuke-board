package kuke.board.articleread.client;

// command 서버로 데이터를 요청하기 위한 client class

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
@RequiredArgsConstructor
public class ViewClient {
    private RestClient restClient;
    @Value("${endpoints.kuke-board-view-service.url}")
    private String viewServiceUrl;

    @PostConstruct
    public void initRestClient() {
        restClient = RestClient.create(viewServiceUrl);
    }

    // [2025.05.11] 게시글 조회 최적화 구현 - 조회수 캐시
    // 메소드 파라미터가 cache의 key로 사용
    // [동작과정]
    // 1. 처음에 Redis에서 데이터를 조회해본다.
    // 2. Redis에 데이터가 없었다면, 아래 count() 메소드 내부 로직이 호출되면서, viewService로 원본 데이터를 요청한다.
    //    그리고, Redis에 데이터를 넣고 응답한다.
    // 3. Redis에 데이터가 있었다면, 그 데이터를 그대로 바로 반환한다.
    @Cacheable(key = "#articleId", value = "articleViewCount")
    public long count(Long articleId) {

        log.info("[ViewClient.count] articleId = {}", articleId);

        try {
            return restClient.get()
                    .uri("/v1/article-views/articles/{articleId}/count", articleId)
                    .retrieve()
                    .body(Long.class);
        }
        catch (Exception e) {
            log.error("[ViewClient.count] articleId = {}", articleId, e);
            return 0;
        }
    }
}
