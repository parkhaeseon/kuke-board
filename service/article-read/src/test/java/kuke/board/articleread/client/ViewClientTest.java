package kuke.board.articleread.client;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ViewClientTest {
    @Autowired
    ViewClient viewClient;

    @Test
    void readCacheableTest() throws InterruptedException {
        viewClient.count(1L); // 캐시가 없으니 로그 한 번 출력
        viewClient.count(1L); // 캐시에 데이터가 있기 때문에 로그 미출력
        viewClient.count(1L); // 캐시에 데이터가 있기 때문에 로그 미출력

        TimeUnit.SECONDS.sleep(3); // redis가 1초 후에 만료이므로 3초 후에는 log 출력
        viewClient.count(1L);
    }

    // [캐시 최적화 전략 설계 - 기존 캐시 전략의 제약]
    @Test
    void readCacheableMultiThreadTest() throws InterruptedException {
        // 5개의 ThreadPool을 만들어줌.
        // 5개의 ThreadPool로 동시 요청을 할 것임.
        ExecutorService executor = Executors.newFixedThreadPool(5);

        viewClient.count(1L); // 캐시가 없으니 초기화 용도

        // 각각 한 번 마다 위 TheadPool로 5개씩 요청

        for(int i=0; i<5; i++) {

            CountDownLatch latch = new CountDownLatch(5);

            for(int j=0; j<5; j++) {
                executor.submit(() -> {
                    viewClient.count(1L);
                    latch.countDown();
                });
            }

            latch.await(); // latch가 끝날때까지 대기
            TimeUnit.SECONDS.sleep(2); // 캐시가 만료될때까지 2초 대기
            System.out.println("■■■ cache expired ■■■");
            // 아래 로그를 보면 캐치가 expired 될때마다 원본 데이터 요청
        }
    }

    /**
     * ■■■ cache expired ■■■
     * 2025-05-25T17:01:15.083+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-2] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:15.083+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-5] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:15.086+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-4] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:15.086+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-3] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:15.083+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-1] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * ■■■ cache expired ■■■
     * 2025-05-25T17:01:17.256+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-3] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:17.256+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-4] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:17.257+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-5] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:17.258+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-1] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:17.260+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-2] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * ■■■ cache expired ■■■
     * 2025-05-25T17:01:19.431+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-3] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:19.431+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-2] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:19.431+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-1] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:19.435+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-5] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:19.436+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-4] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * ■■■ cache expired ■■■
     * 2025-05-25T17:01:21.652+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-4] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:21.662+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-2] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:21.670+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-5] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:21.693+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-1] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     * 2025-05-25T17:01:21.695+09:00  INFO 19036 --- [kuke-board-article-read-service] [pool-2-thread-3] k.board.articleread.client.ViewClient    : [ViewClient.count] articleId = 1
     */
}