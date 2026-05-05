package kuke.board.articleread.data;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.util.random.RandomGenerator;

public class DataInitializer {

    /**
     * 2025.05.05 [인기글 producer&consumer 테스트] 강의 약 1분 10초
     * hot-article은 consumer로서 이벤트를 받아서 인기글 생성에 활용.
     */

    RestClient articleServiceClient = RestClient.create("http://localhost:9000");
    RestClient commentServiceClient = RestClient.create("http://localhost:9001");
    RestClient likeServiceClient    = RestClient.create("http://localhost:9002");
    RestClient viewServiceClient    = RestClient.create("http://localhost:9003");

    @Test
    void initialize() {
        // 게시글은 임의로 30건
        for(int i=0; i<30; i++) {
            Long articleId = createArticle();
            System.out.println("articleId = " + articleId);
            long commentCount = RandomGenerator.getDefault().nextLong(10);
            long likeCount = RandomGenerator.getDefault().nextLong(10);
            long viewCount = RandomGenerator.getDefault().nextLong(200);

            createComment(articleId, commentCount);
            like(articleId, likeCount);
            view(articleId, viewCount);
        }
    }

    Long createArticle() {
        return articleServiceClient.post()
                .uri("/v1/articles")
                .body(new ArticleCreateRequest("title", "content", 1L, 1L))
                .retrieve()
                .body(ArticleResponse.class)
                .getArticleId();
    }

    void createComment(Long articleId, long commentCount) {
        while (commentCount-- > 0) {
            commentServiceClient.post()
                    .uri("/v2/comments")
                    .body(new CommentCreateRequest(articleId, "content", 1L))
                    .retrieve();
        }
    }

    void like(Long articleId, long likeCount) {
        while (likeCount-- > 0) {
            likeServiceClient.post()
                    .uri("/v1/article-likes/articles/{articleId}/users/{userId}/pessimistic-lock-1",
                            articleId, likeCount)
                    .retrieve(); // 좋아요는 userId가 유니크 해야 집계됨
        }
    }

    void view(Long articleId, long viewCount) {
        while (viewCount-- > 0) {
            viewServiceClient.post()
                    .uri("/v1/article-views/articles/{articleId}/users/{userId}", articleId, viewCount)
                    .retrieve();
        }
    }

    @Getter
    @AllArgsConstructor
    static class LikeCreateRequest {
        private Long articleId;
        // 루트 댓글로 가정할거라서 path 정보는 test X
    }

    @Getter
    @AllArgsConstructor
    static class CommentCreateRequest {
        private Long articleId;
        private String content;
        private Long writerId;
        // 루트 댓글로 가정할거라서 path 정보는 test X
    }

    @Getter
    @AllArgsConstructor
    static class ArticleCreateRequest {
        private String title;
        private String content;
        private Long writerId;
        private Long boardId;
    }

    @Getter
    static class ArticleResponse {
        private Long articleId;
    }
}
