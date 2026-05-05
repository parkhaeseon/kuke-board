package kuke.board.like.api;

import kuke.board.like.service.response.ArticleLikeResponse;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LikeApiTest {
    RestClient restClient = RestClient.create("http://localhost:9002");

    @Test
    void likeAndUnlikeTest() {
        Long articleId = 9999L;

        like(articleId, 1L);
        like(articleId, 2L);
        like(articleId, 3L);

        ArticleLikeResponse response1 = read(articleId, 1L);
        ArticleLikeResponse response2 = read(articleId, 2L);
        ArticleLikeResponse response3 = read(articleId, 3L);

        System.out.println("[like]");
        System.out.println("response1 = " + response1);
        System.out.println("response2 = " + response2);
        System.out.println("response3 = " + response3);

        unlike(articleId, 1L);
        unlike(articleId, 2L);
        unlike(articleId, 3L);

        System.out.println("[unlike]");
        System.out.println("response1 = " + response1);
        System.out.println("response2 = " + response2);
        System.out.println("response3 = " + response3);
    }

    void like(Long articleId, Long userId) {
        restClient.post()
                .uri("/v1/article-likes/articles/{articleId}/users/{userId}", articleId, userId)
                .retrieve();
    }

    void unlike(Long articleId, Long userId) {
        restClient.delete()
                .uri("/v1/article-likes/articles/{articleId}/users/{userId}", articleId, userId)
                .retrieve();
    }

    ArticleLikeResponse read(Long articleId, Long userId) {
        return restClient.get()
                .uri("/v1/article-likes/articles/{articleId}/users/{userId}", articleId, userId)
                .retrieve()
                .body(ArticleLikeResponse.class);
    }

    // 아래부터 Lock

    void like(Long articleId, Long userId, String lockType) {
        restClient.post()
                .uri("/v1/article-likes/articles/{articleId}/users/{userId}/" + lockType, articleId, userId)
                .retrieve();
    }

    void unlike(Long articleId, Long userId, String lockType) {
        restClient.delete()
                .uri("/v1/article-likes/articles/{articleId}/users/{userId}/" + lockType, articleId, userId)
                .retrieve();
    }

    @Test
    void likePerformaceTest() throws InterruptedException {
        ExecutorService executorService = Executors.newFixedThreadPool(100);
        likePerformaceTest(executorService, 1111L, "pessimistick-lock-1");
        likePerformaceTest(executorService, 2222L, "pessimistick-lock-2");
        likePerformaceTest(executorService, 3333L, "optimistick-lock");
    }

    void likePerformaceTest(ExecutorService executorService, Long articleId, String lockType) throws InterruptedException {

        CountDownLatch latch = new CountDownLatch(3000); // 각각 3000번 씩 호출
        System.out.println(lockType + " ■■■■■■■■■■■■■■■■■■■■■■■■■■■");
        System.out.println(lockType + " start");

        like(articleId, 1L, lockType); // 최초 요청 시에는 레코드가 초기화되지 않은 경우가 있어서 한 번 먼저 호출

        long start = System.nanoTime();
        for(int i=0; i<3000; i++) {
            long userId = i + 2;
            executorService.submit(() -> {
                like(articleId, userId, lockType);
                latch.countDown();
            });
        }

        latch.await(); // latch가 끝날 때까지 기다림.

        long end = System.nanoTime();

        System.out.println("lockTyp = " + lockType + ", time = " + (end - start) / 1000000 + "ms");

        Long count = restClient.get()
                .uri("/v1/article-likes/articles/{articleId}/count", articleId)
                .retrieve()
                .body(Long.class);
        System.out.println("count = " + count);
        System.out.println(lockType + " ■■■■■■■■■■■■■■■■■■■■■■■■■■■");

        /**
         * optimistick-lock의 결과가 왜 3001이 아닐까?
         * 동시 요청이 들어왔을 때 version으로 인해서 충돌을 감지해서 롤백을 해버림.
         * 그렇기 때문에 동시 요청이 많을 때 실패하는 케이스가 많음.
         * 그래서 count가 적게 나옴.
         */

        /**
         * 아래는 결과
         * pessimistick-lock-1 ■■■■■■■■■■■■■■■■■■■■■■■■■■■
         * pessimistick-lock-1 start
         * lockTyp = pessimistick-lock-1, time = 76731ms
         * count = 3001
         * pessimistick-lock-1 ■■■■■■■■■■■■■■■■■■■■■■■■■■■
         * pessimistick-lock-2 ■■■■■■■■■■■■■■■■■■■■■■■■■■■
         * pessimistick-lock-2 start
         * lockTyp = pessimistick-lock-2, time = 127529ms
         * count = 3001
         * pessimistick-lock-2 ■■■■■■■■■■■■■■■■■■■■■■■■■■■
         * optimistick-lock ■■■■■■■■■■■■■■■■■■■■■■■■■■■
         * optimistick-lock start
         * lockTyp = optimistick-lock, time = 61606ms
         * count = 385
         * optimistick-lock ■■■■■■■■■■■■■■■■■■■■■■■■■■■
         */
    }
}
