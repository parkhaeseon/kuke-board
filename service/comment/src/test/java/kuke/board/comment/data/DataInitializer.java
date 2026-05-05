package kuke.board.comment.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import kuke.board.comment.entity.Comment;
import kuke.board.common.snowflake.Snowflake;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SpringBootTest
public class DataInitializer {
    @PersistenceContext
    EntityManager entityManager;
    @Autowired
    TransactionTemplate transactionTemplate;
    Snowflake snowflake = new Snowflake();
    // CountDownLatch : 다른 쓰레드에서 수행하는 작업을 기다리도록 도와주는 CLASS
    CountDownLatch latch = new CountDownLatch(EXECUTE_COUNT);

    static final int BULK_INSERT_SIZE = 2000;
    static final int EXECUTE_COUNT = 6000;

    @Test
    void initialize() throws InterruptedException {
        // ExecutorService : 병렬 작업을 간단하게 활용할 수 있게 도와주는 Java의 API
        ExecutorService executorService = Executors.newFixedThreadPool(10); // 10개의 쓰레드

        for(int i=0; i < EXECUTE_COUNT; i++) {
            executorService.submit(() -> {
                insert();
                latch.countDown(); // 횟수 차감(실행 완료)
                System.out.println("latch.getCount() = " + latch.getCount());
            });
        }

        latch.await();
        executorService.shutdown();
    }

    void insert() {
        // 트랜잭션템플릿을 통해서 2,000개의 쿼리문을 수행하면,
        // 트랜잭션이 종료될 때 한 번에 삽입됨.
        transactionTemplate.executeWithoutResult(status -> {

            Comment prev = null;

            for(int i=0; i<BULK_INSERT_SIZE; i++) {

                Comment comment = Comment.create(
                        snowflake.nextId(),
                        "content",
                        i%2 == 0 ? null : prev.getCommentId(), // 2 depth
                        1L,
                        1L
                );

                prev = comment;

                // 엔티티매니저를 이용해서 persist 수행
                entityManager.persist(comment);
            }
        });
    }
}