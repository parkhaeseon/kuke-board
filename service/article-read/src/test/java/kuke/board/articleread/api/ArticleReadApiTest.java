package kuke.board.articleread.api;

import kuke.board.articleread.service.response.ArticleReadPageResonse;
import kuke.board.articleread.service.response.ArticleReadResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.util.List;

public class ArticleReadApiTest {
    RestClient articleReadRestClient = RestClient.create("http://localhost:9005");

    // [게시글 목록 최적화 전략 구형 테스트] 강의 약 40초 경
    RestClient articleRestClient = RestClient.create("http://localhost:9000");
    // 원본 데이터를 가져와서 articleRead랑 article에서 조회한 데이터가 일치하는지 확인
    
    // [게시글 조회 최적화 전략 구현 테스트] 약 3분 30초
    @Test
    void readTest() {
        ArticleReadResponse response = articleReadRestClient.get()
                .uri("/v1/articles/{articleId}", 181380359821606912L)
                .retrieve()
                .body(ArticleReadResponse.class);// 응답

        // ArticleQueryModel repostiory에 데이터가 있어야하기 때문에 fetch 메소드의 로그는 출력되지 않아야함.
        System.out.println("response: " + response);

        // 위의 Test는 fetch 로그를 남기지 말아야함.
        // → ArticleReadService.java의 68번째 line

        // 과거 Data 테스트 : 162176475021340672 → fetch 메소드에서 log가 남아야함.
    }

    // [게시글 조회 최적화 전략 구현 테스트] 약 5분 30초
    @Test
    void readTest2() {
        ArticleReadResponse response = articleReadRestClient.get()
                .uri("/v1/articles/{articleId}", 162176475021340672L)
                .retrieve()
                .body(ArticleReadResponse.class);// 응답

        // 과거 Data 테스트 : 162176475021340672 → fetch 메소드에서 log가 남아야함.
        System.out.println("response: " + response);

        /** log
         * [ViewClient.count] articleId = 181380359821606912
         * [ArticleQueryModel.fetch] fetch data : articleId = 162176475021340672, isPresent = true
         * [ViewClient.count] articleId = 162176475021340672
         */
        // 단, 다시 호출하면 ArticleQueryModel repository에 저장되기 때문에 fetch() log는 남지 않음.
    }

    // [게시글 목록 최적화 전략 구형 테스트] 강의 약 1분 30초 경
    // [ArticleReadService.readAllInfiniteScrollArticleIds] return redis data
    @Test
    void readAllTest() {
        ArticleReadPageResonse response1 = articleReadRestClient.get()
                .uri("/v1/articles?boardId=%s&page=%s&pageSize=%s".formatted(1L, 1L, 5))
                .retrieve()
                .body(ArticleReadPageResonse.class);
        System.out.println("response1.getArticleCount() = " + response1.getArticleCount());
        for(ArticleReadResponse article: response1.getArticles()) {
            System.out.println("article.getArticleId() = " + article.getArticleId());
        }

        // 원본데이터에서 가져옴
        ArticleReadPageResonse response2 = articleRestClient.get()
                .uri("/v1/articles?boardId=%s&page=%s&pageSize=%s".formatted(1L, 1L, 5))
                .retrieve()
                .body(ArticleReadPageResonse.class);
        System.out.println("response2.getArticleCount() = " + response2.getArticleCount());
        for(ArticleReadResponse article: response2.getArticles()) {
            System.out.println("article.getArticleId() = " + article.getArticleId());
        }
    }


    // [게시글 목록 최적화 전략 구형 테스트] 강의 약 3분 30초 경
    // [ArticleReadService.readAllInfiniteScrollArticleIds] return orgin data
    @Test
    void readAllTest2() {
        ArticleReadPageResonse response1 = articleReadRestClient.get()
                .uri("/v1/articles?boardId=%s&page=%s&pageSize=%s".formatted(1L, 3000L, 5))
                .retrieve()
                .body(ArticleReadPageResonse.class);
        System.out.println("response1.getArticleCount() = " + response1.getArticleCount());
        for(ArticleReadResponse article: response1.getArticles()) {
            System.out.println("article.getArticleId() = " + article.getArticleId());
        }

        // 원본데이터에서 가져옴
        ArticleReadPageResonse response2 = articleRestClient.get()
                .uri("/v1/articles?boardId=%s&page=%s&pageSize=%s".formatted(1L, 3000L, 5))
                .retrieve()
                .body(ArticleReadPageResonse.class);
        System.out.println("response2.getArticleCount() = " + response2.getArticleCount());
        for(ArticleReadResponse article: response2.getArticles()) {
            System.out.println("article.getArticleId() = " + article.getArticleId());
        }
    }

    // [ArticleReadService.readAllInfiniteScrollArticleIds] return redis data
    @Test
    void readAllInfiniteScrollTest() {
        List<ArticleReadResponse> response1 = articleReadRestClient.get()
                .uri("/v1/articles/infinite-scroll?boardId=%s&pageSize=%s".formatted(1L, 5L))
                .retrieve()
                .body(new ParameterizedTypeReference<List<ArticleReadResponse>>() {
                });
        for(ArticleReadResponse response: response1) {
            System.out.println("response1: " + response.getArticleId());
        }

        List<ArticleReadResponse> response2 = articleRestClient.get()
                .uri("/v1/articles/infinite-scroll?boardId=%s&pageSize=%s".formatted(1L, 5L))
                .retrieve()
                .body(new ParameterizedTypeReference<List<ArticleReadResponse>>() {
                });
        for(ArticleReadResponse response: response2) {
            System.out.println("response2: " + response.getArticleId());
        }
    }

    // [게시글 목록 최적화 전략 구형 테스트] 강의 약 6분 20초 경
    // 위에서 실행한 가장 마지막 article id : 184931624401485824
    // [ArticleReadService.readAllInfiniteScrollArticleIds] return redis data
    @Test
    void readAllInfiniteScrollTest2() {
        List<ArticleReadResponse> response1 = articleReadRestClient.get()
                .uri("/v1/articles/infinite-scroll?boardId=%s&pageSize=%s&lastArticleId=%s".formatted(1L, 5L, 184931624401485824L))
                .retrieve()
                .body(new ParameterizedTypeReference<List<ArticleReadResponse>>() {
                });
        for(ArticleReadResponse response: response1) {
            System.out.println("response1: " + response.getArticleId());
        }

        List<ArticleReadResponse> response2 = articleRestClient.get()
                .uri("/v1/articles/infinite-scroll?boardId=%s&pageSize=%s&lastArticleId=%s".formatted(1L, 5L, 184931624401485824L))
                .retrieve()
                .body(new ParameterizedTypeReference<List<ArticleReadResponse>>() {
                });
        for(ArticleReadResponse response: response2) {
            System.out.println("response2: " + response.getArticleId());
        }
    }
}
