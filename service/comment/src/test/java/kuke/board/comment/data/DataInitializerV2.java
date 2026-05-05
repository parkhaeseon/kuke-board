package kuke.board.comment.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import kuke.board.comment.entity.Comment;
import kuke.board.comment.entity.CommentPath;
import kuke.board.comment.entity.CommentV2;
import kuke.board.common.snowflake.Snowflake;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SpringBootTest
public class DataInitializerV2 {
    @PersistenceContext
    EntityManager entityManager;
    @Autowired
    TransactionTemplate transactionTemplate;
    Snowflake snowflake = new Snowflake();
    // CountDownLatch : 다른 쓰레드에서 수행하는 작업을 기다리도록 도와주는 CLASS
    CountDownLatch latch = new CountDownLatch(EXECUTE_COUNT);

    static final int BULK_INSERT_SIZE = 2000;
    static final int EXECUTE_COUNT = 6000;

    // application.yml에서 show-sql: false로 변경할 것

    @Test
    void initialize() throws InterruptedException {
        // ExecutorService : 병렬 작업을 간단하게 활용할 수 있게 도와주는 Java의 API
        ExecutorService executorService = Executors.newFixedThreadPool(10); // 10개의 쓰레드

        // 멀티쓰레드 환경에서 동시에 삽입이 될텐데
        // path는 unique index로 만들어져 있기 때문에 독립적인 경로로 만들어져야함.
        // start와 end로 범위를 정해주어서 범위가 중복되지 않게 하도록 하기 위함.
        for(int i=0; i < EXECUTE_COUNT; i++) {
            int start = i * BULK_INSERT_SIZE;
            int end = (i + 1) * BULK_INSERT_SIZE;
            executorService.submit(() -> {
                insert(start, end);
                latch.countDown(); // 횟수 차감(실행 완료)
                System.out.println("latch.getCount() = " + latch.getCount());
            });
        }

        latch.await();
        executorService.shutdown();
    }

    void insert(int start, int end) {
        // 트랜잭션템플릿을 통해서 2,000개의 쿼리문을 수행하면,
        // 트랜잭션이 종료될 때 한 번에 삽입됨.
        transactionTemplate.executeWithoutResult(status -> {

            // 범위에 대해서 for문을 돌면서 i 값을 넣어주면
            // i는 모든 멀티쓰레드에서 중복없이 숫자가 만들어짐.
            for(int i=start; i<end; i++) {

                CommentV2 comment = CommentV2.create(
                        snowflake.nextId(),
                        "content",
                        1L,
                        1L,
                        toPath(i)
                );

                // 엔티티매니저를 이용해서 persist 수행
                entityManager.persist(comment);
            }
        });
    }

    private static final String CHARSET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    // 1 depth당 5글자
    private static final int DEPTH_CHUNK_SIZE = 5;

    CommentPath toPath(int value) {
        String path = "";
        for(int i=0; i < DEPTH_CHUNK_SIZE; i++) {
            path = CHARSET.charAt(value % CHARSET.length()) + path;
            value /= CHARSET.length();
        }
        return CommentPath.create(path);
    }
}