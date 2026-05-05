package kuke.board.view.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import kuke.board.view.entity.ArticleViewCount;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ArticleViewCountBackUpRepositoryTest {
    @Autowired
    ArticleViewCountBackUpRepository articleViewCountBackUpRepository;
    @PersistenceContext
    EntityManager entityManager;

    @Test
    @Transactional
    void updateViewCountTest() {
        // given
        articleViewCountBackUpRepository.save(
                ArticleViewCount.init(1L, 0L)
        );
        entityManager.flush();
        entityManager.clear();
        /**
         * clear 메서드는 영속성 컨텍스트의 모든 엔티티를 초기화하는 역할을 한다.
         *
         * 즉, 영속성 컨텍스트에 캐시된 모든 엔티티를 제거하고, 1차 캐시를 비우는 역할을 수행한다.
         * 이후에 다시 엔티티를 사용할 때는 데이터베이스로부터 다시 로딩하게 된다. clear 메서드는 트랜잭션 범위 내에서 사용할 수 있다.
         *
         * clear 메서드는 영속성 컨텍스트의 캐시를 초기화하여 엔티티를 다시 로딩할 때 사용되며, 영속성 컨텍스트는 여전히 활성화된 상태이다.
         */

        // when
        // update된게 있으면 1, 없으면 0을 반환.
        int result1 = articleViewCountBackUpRepository.updateViewCount(1L, 100L);
        int result2 = articleViewCountBackUpRepository.updateViewCount(1L, 300L);
        int result3 = articleViewCountBackUpRepository.updateViewCount(1L, 200L);

        /**
         * 동시에 요청이 여러개가 올 때 조회수 집계가 빠르게 올라갈수 있다.
         * 백업하는 시점에 100이 호출된 다음에 300이 호출되고 그 다음에 200에 대해 udpate 시도가 될 수 있다.
         * 조회수는 항상 올라가야함.
         */

        // then
        assertThat(result1).isEqualTo(1);
        assertThat(result2).isEqualTo(1);
        assertThat(result3).isEqualTo(0);

        ArticleViewCount articleViewCount = articleViewCountBackUpRepository.findById(1L).get();
        assertThat(articleViewCount.getViewCount()).isEqualTo(300L);

        System.out.println("result1: " + result1 + ", result2: " + result2 + ", result3: " + result3);
    }
}