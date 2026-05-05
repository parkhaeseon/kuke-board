package kuke.board.comment.api;


import kuke.board.comment.service.response.CommentPageResponse;
import kuke.board.comment.service.response.CommentResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.util.List;

public class CommentApiTest {
    RestClient restClient = RestClient.create("http://localhost:9001");

    @Test
    void create() {
        CommentResponse response1 = createComment(new CommentCreateRequest(1L, "my content1", null, 1L));
        CommentResponse response2 = createComment(new CommentCreateRequest(1L, "my content2", response1.getCommentId(), 1L));
        CommentResponse response3 = createComment(new CommentCreateRequest(1L, "my content3", response1.getCommentId(), 1L));

        System.out.println("commentId = %s".formatted(response1.getCommentId()));
        System.out.println("    commentId = %s".formatted(response2.getCommentId()));
        System.out.println("    commentId = %s".formatted(response3.getCommentId()));

//        commentId = 168688230868307968
//            commentId = 168688236027301888
//            commentId = 168688236278960128
    }

    @Test
    void read() {
        CommentResponse response = restClient.get()
                .uri("/v1/comments/{commentId}", 168688236027301888L)
                .retrieve()
                .body(CommentResponse.class);

        System.out.println("response = " + response);
    }

    @Test
    void delete() {
        //        commentId = 168688230868307968 - X
        //            commentId = 168688236027301888 - X
        //            commentId = 168688236278960128 - X

        // 먼저 삭제
//        restClient.delete()
//                .uri("/v1/comments/{commentId}", 168688230868307968L)
//                .retrieve();

//        restClient.delete()
//                .uri("/v1/comments/{commentId}", 168688236027301888L)
//                .retrieve();

        restClient.delete()
                .uri("/v1/comments/{commentId}", 168688236278960128L)
                .retrieve();
    }

    @Test
    void readAll() {
        CommentPageResponse response = restClient.get()
                .uri("/v1/comments?articleId=1&page=1&pageSize=10")
                .retrieve()
                .body(CommentPageResponse.class);

        System.out.println("response.getCommentCount() = " + response.getCommentCount());
        for (CommentResponse comment : response.getComments()) {
            // 1 depth 댓글이 아니라면
            if(!comment.getCommentId().equals(comment.getParentCommentId())) {
                System.out.print("    ");
            }
            System.out.println("comment.getCommentId() = " + comment.getCommentId());
        }

        /**
         * 1번 페이지 수행 결과
         * response.getCommentCount() = 101
         * comment.getCommentId() = 168693775735910400
         *     comment.getCommentId() = 168693775945625603
         * comment.getCommentId() = 168693775756881920
         *     comment.getCommentId() = 168693775933042689
         * comment.getCommentId() = 168693775756881921
         *     comment.getCommentId() = 168693775958208519
         * comment.getCommentId() = 168693775756881922
         *     comment.getCommentId() = 168693775974985737
         * comment.getCommentId() = 168693775756881923
         *     comment.getCommentId() = 168693775937236995
         */
    }

    @Test
    void readAllInfiniteScroll() {
        List<CommentResponse> response1 = restClient.get()
                .uri("/v1/comments/infinite-scroll?articleId=1&pageSize=5")
                .retrieve()
                .body(new ParameterizedTypeReference<List<CommentResponse>>() {
                });
        System.out.println("firstPage");
        for(CommentResponse comment : response1) {
            // 1 depth 댓글이 아니라면
            if(!comment.getCommentId().equals(comment.getParentCommentId())) {
                System.out.print("    ");
            }
            System.out.println("comment.getCommentId() = " + comment.getCommentId());
        }

        Long lastParentCommentId = response1.getLast().getParentCommentId();
        Long lastCommentId = response1.getLast().getCommentId();

        List<CommentResponse> response2 = restClient.get()
                .uri("/v1/comments/infinite-scroll?articleId=1&pageSize=5&lastParentCommentId=%s&lastCommentId=%s"
                        .formatted(lastParentCommentId, lastCommentId))
                .retrieve()
                .body(new ParameterizedTypeReference<List<CommentResponse>>() {
                });
        System.out.println("secondPage");
        for(CommentResponse comment : response2) {
            // 1 depth 댓글이 아니라면
            if(!comment.getCommentId().equals(comment.getParentCommentId())) {
                System.out.print("    ");
            }
            System.out.println("comment.getCommentId() = " + comment.getCommentId());
        }

        /**
         * firstPage
         * comment.getCommentId() = 168693775735910400
         *     comment.getCommentId() = 168693775945625603
         * comment.getCommentId() = 168693775756881920
         *     comment.getCommentId() = 168693775933042689
         * comment.getCommentId() = 168693775756881921
         * secondPage
         *     comment.getCommentId() = 168693775958208519
         * comment.getCommentId() = 168693775756881922
         *     comment.getCommentId() = 168693775974985737
         * comment.getCommentId() = 168693775756881923
         *     comment.getCommentId() = 168693775937236995
         */
    }

    CommentResponse createComment(CommentCreateRequest request) {
        return restClient.post()
                .uri("/v1/comments")
                .body(request) // body
                .retrieve()// 호출
                .body(CommentResponse.class); // 응답
    }

    @Getter
    @AllArgsConstructor
    public static class CommentCreateRequest {
        private Long articleId;
        private String content;
        private Long parentCommentId;
        private Long writerId;
    }
}
