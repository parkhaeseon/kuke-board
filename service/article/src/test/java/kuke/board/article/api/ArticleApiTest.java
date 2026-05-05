package kuke.board.article.api;

import kuke.board.article.entity.Article;
import kuke.board.article.service.request.ArticleCreateRequest;
import kuke.board.article.service.response.ArticlePageResponse;
import kuke.board.article.service.response.ArticleResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.util.List;

public class ArticleApiTest {
    RestClient restClient = RestClient.create("http://localhost:9000");

    @Test
    void createTest() {
        ArticleResponse response = create(new ArticleCreateRequest(
                "hi", "my content", 1L, 2L
        ));

        /**
         * 2025.05.06 강의 약 2분 40초
         * 이걸로 테스트하면 게시글이 생성될 것이고, outbox 테이블에 데이터가 쌓일거임.
         * 2025-05-06T14:45:35.603+09:00  INFO 23568 --- [kuke-board-article-service] [nio-9000-exec-1] k.b.c.outboxmessagerelay.MessageRelay    : [MessageRelay.createOutbox] outboxEvent: OutboxEvent(outbox=Outbox(outboxId=178019412992020480, eventType=ARTICLE_CREATED, payload={"eventId":178019412995989504,"type":"ARTICLE_CREATED","payload":{"articleId":178019409584062464,"title":"hi","content":"my content","boardId":2,"writerId":1,"createdAt":[2025,5,6,14,45,34,686911100],"modifiedAt":[2025,5,6,14,45,34,686911100],"boardArticleCount":1}}, shardKey=2, createdAt=2025-05-06T14:45:35.589808800))
         * Hibernate: select o1_0.outbox_id,o1_0.created_at,o1_0.event_type,o1_0.payload,o1_0.shard_key from outbox o1_0 where o1_0.outbox_id=?
         * Hibernate: insert into outbox (created_at,event_type,payload,shard_key,outbox_id) values (?,?,?,?,?)
         * ...전송완료되면 delete...
         * Hibernate: delete from outbox where outbox_id=?
         *
         * 참고로 카프카가 꺼져있어도 outbox 테이블에는 데이터 쌓임.
         */

        System.out.println("response = " + response);
    }

    @Test
    void readTest() {
        ArticleResponse response = read(161118578367205376L);
        System.out.println("response = " + response);
    }

    @Test
    void updateTest() {
        ArticleResponse response = read(161118578367205376L);
        System.out.println("[Before] response = " + response);
        update(161118578367205376L);
        response = read(161118578367205376L);
        System.out.println("[After] response = " + response);
    }

    @Test
    void deleteTest() {
        ArticleResponse response = read(161118578367205376L);
        System.out.println("[Before] response = " + response);
        delete(161118578367205376L);
    }

    @Test
    void readAllTest() {
        // page : 현재 페이지
        // pageSize : 페이지당 게시글 개수, 30
        // movablePageCount : 이동 가능한 페이지 개수, 10
        ArticlePageResponse response = restClient.get()
                .uri("/v1/articles?boardId=1&pageSize=30&page=50000")
                .retrieve()
                .body(ArticlePageResponse.class);

        System.out.println("response.getArticleCount() = " + response.getArticleCount());
        for(ArticleResponse article : response.getArticles()) {
            System.out.println("articleId = " + article.getArticleId());
        }
    }

    @Test
    void readAllInfiniteScrollTest() {
        // boardId :
        // pageSize :
        // lastArticleId :
        List<ArticleResponse> articleResponses1 = restClient.get()
                .uri("/v1/articles/infinite-scroll?boardId=1&pageSize=5")
                .retrieve()
                .body(new ParameterizedTypeReference<List<ArticleResponse>>() {
                });

        System.out.println("firstPage");
        for(ArticleResponse articleResponse : articleResponses1) {
            System.out.println("[1] articleId = " + articleResponse.getArticleId());
        }

        Long lastArticleId = articleResponses1.getLast().getArticleId();
        List<ArticleResponse> articleResponses2 = restClient.get()
                .uri("/v1/articles/infinite-scroll?boardId=1&pageSize=5&lastArticleId=%s".formatted(lastArticleId))
                .retrieve()
                .body(new ParameterizedTypeReference<List<ArticleResponse>>() {
                });
        System.out.println("[lastArticleId] " + lastArticleId);
        System.out.println("secondPage");
        for(ArticleResponse articleResponse : articleResponses2) {
            System.out.println("[2] articleId = " + articleResponse.getArticleId());
        }
    }

    void delete(Long articleId) {
        restClient.delete()
                .uri("/v1/articles/{articleId}", articleId)
                .retrieve();
    }

    ArticleResponse read(Long articleId) {
        return restClient.get()
                .uri("/v1/articles/{articleId}", articleId)
                .retrieve()
                .body(ArticleResponse.class);
    }

    void update(Long articleId) {
         restClient.put()
                 .uri("/v1/articles/{articleId}", articleId)
                 .body(new ArticleUpdateRequest("hi 3", "my content 33"))
                 .retrieve();
    }

    ArticleResponse create(ArticleCreateRequest request) {
        return restClient.post()
                .uri("/v1/articles")
                .body(request)
                .retrieve()
                .body(ArticleResponse.class);
    }

    @Getter
    @AllArgsConstructor // 생성자
    static class ArticleCreateRequest {
        private String title;
        private String content;
        private Long writerId;
        private Long boardId;
    }

    @Getter
    @AllArgsConstructor // 생성자
    public class ArticleUpdateRequest {
        private String title;
        private String content;
    }

    // 아래부터 게시글 수 TEST(LOCK 관련)

    @Test
    void countTest() {
        ArticleResponse response = create(new ArticleCreateRequest("hi", "my content", 1L, 2L));

        Long count1 = restClient.get()
                .uri("/v1/articles/boards/{boardId}/count", 2L)
                .retrieve()
                .body(Long.class);

        System.out.println("count1 = " + count1);

        restClient.delete()
                .uri("/v1/articles/{articleId}", response.getArticleId())
                .retrieve();

        Long count2 = restClient.get()
                .uri("/v1/articles/boards/{boardId}/count", 2L)
                .retrieve()
                .body(Long.class);

        System.out.println("count2 = " + count2);
    }

}