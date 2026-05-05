package kuke.board.comment.api;


import kuke.board.comment.repository.CommentRepositoryV2;
import kuke.board.comment.service.response.CommentPageResponse;
import kuke.board.comment.service.response.CommentResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.util.List;

public class CommentApiV2Test {
    RestClient restClient = RestClient.create("http://localhost:9001");

    @Test
    void create() {
        CommentResponse response1 = create(new CommentCreateRequestV2(1L, "my content1", null, 1L));
        CommentResponse response2 = create(new CommentCreateRequestV2(1L, "my content2", response1.getPath(), 1L));
        CommentResponse response3 = create(new CommentCreateRequestV2(1L, "my content3", response2.getPath(), 1L));

        System.out.println("response1.getPath()      = %s".formatted(response1.getPath()));
        System.out.println("response1.getCommentId() = %s".formatted(response1.getCommentId()));
        System.out.println("        response2.getPath()      = %s".formatted(response2.getPath()));
        System.out.println("        response2.getCommentId() = %s".formatted(response2.getCommentId()));
        System.out.println("            response3.getPath()      = %s".formatted(response3.getPath()));
        System.out.println("            response3.getCommentId() = %s".formatted(response3.getCommentId()));

//        response1.getPath()      = 00002
//        response1.getCommentId() = 173064215672942592
//            response2.getPath()      = 0000200000
//            response2.getCommentId() = 173064216427917312
//                response3.getPath()      = 000020000000000
//                response3.getCommentId() = 173064216641826816
    }

    @Test
    void read() {
        CommentResponse response = restClient.get()
                .uri("/v2/comments/{commentId}", 173064215672942592L)
                .retrieve()
                .body(CommentResponse.class);

        System.out.println("response = " + response);
    }

    @Test
    void delete() {
        restClient.delete()
                .uri("/v2/comments/{commentId}", 173064215672942592L)
                .retrieve();
    }

    @Test
    void readAll() {
        CommentPageResponse response = restClient.get()
                .uri("/v2/comments?articleId=1&pageSize=10&page=50000")
                .retrieve()
                .body(CommentPageResponse.class);

        System.out.println("response.getCommentCount() = " + response.getCommentCount());
        for(CommentResponse comment : response.getComments()) {
            System.out.println("comment.getCommentId() = " + comment.getCommentId());
        }

        /**
         * comment.getCommentId() = 173438226942029825
         * comment.getCommentId() = 173438227168522240
         * comment.getCommentId() = 173438227168522242
         * comment.getCommentId() = 173438227172716548
         * comment.getCommentId() = 173438227172716552
         * comment.getCommentId() = 173438227176910848
         * comment.getCommentId() = 173438227176910853
         * comment.getCommentId() = 173438227176910856
         * comment.getCommentId() = 173438227176910860
         * comment.getCommentId() = 173438227176910864
         */
    }

    CommentResponse create(CommentCreateRequestV2 request) {
        return restClient.post()
                .uri("/v2/comments")
                .body(request)
                .retrieve()
                .body(CommentResponse.class);
    }

    @Test
    void readAllinfiniteScroll() {
        // 무한스크롤 방식 첫번째페이지(화면) 댓글 5개
        List<CommentResponse> response1 = restClient.get()
                .uri("/v2/comments/infinite-scroll?articleId=1&pageSize=5")
                .retrieve()
                .body(new ParameterizedTypeReference<List<CommentResponse>>() {
                });

        System.out.println("commentId, path");
        for(CommentResponse comment : response1) {
            System.out.println(comment.getCommentId() + ", " + comment.getPath());
        }

        /**
         * 173438226942029825, 00000
         * 173438227168522240, 00001
         * 173438227168522242, 00002
         * 173438227172716548, 00003
         * 173438227172716552, 00004
         */

        System.out.println();

        String lastPath = response1.getLast().getPath();

         // 무한스크롤 방식 두번째페이지(화면) 댓글 5개
        List<CommentResponse> response2 = restClient.get()
                .uri("/v2/comments/infinite-scroll?articleId=1&pageSize=5&lastPath=%s".formatted(lastPath))
                .retrieve()
                .body(new ParameterizedTypeReference<List<CommentResponse>>() {
                });

        for(CommentResponse comment : response2) {
            System.out.println(comment.getCommentId() + ", " + comment.getPath());
        }

        /**
         * 173438227176910848, 00005
         * 173438227176910853, 00006
         * 173438227176910856, 00007
         * 173438227176910860, 00008
         * 173438227176910864, 00009
         */
    }

    @Getter
    @AllArgsConstructor
    public static class CommentCreateRequestV2 {
        private Long articleId;
        private String content;
        //private Long parentCommentId;
        private String parentPath;
        private Long writerId;
    }

    // -----------------
    // 여기부터 게시글별댓글수테이블 TEST(lock)
    @Test
    void countTest() {
        CommentResponse response = create(new CommentCreateRequestV2(2L, "my content1", null, 1L));

        Long count1 = restClient.get()
                .uri("/v2/comments/articles/{articleId}/count", 2L)
                .retrieve()
                .body(Long.class);

        System.out.println("count1 = " + count1);

        restClient.delete()
                .uri("/v2/comments/{commentId}", response.getCommentId())
                .retrieve();

        Long count2 = restClient.get()
                .uri("/v2/comments/articles/{articleId}/count", 2L)
                .retrieve()
                .body(Long.class);

        System.out.println("count2 = " + count2);
    }
}
