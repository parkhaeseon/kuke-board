package kuke.board.hotarticle.repository;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class HotArticleListRepositoryTest {
    @Autowired
    HotArticleListRepository articleListRepository;
    @Autowired
    private HotArticleListRepository hotArticleListRepository;

    @Test
    void addTest() throws InterruptedException {
        // given
        // 임시로 오늘 날짜 설정
        LocalDateTime time = LocalDateTime.of(2024, 7, 24, 0, 0);
        // 임시로 상위 3건의 인기글만 가정
        long limit = 3;

        // when
        hotArticleListRepository.add(1L, time, 2L, limit, Duration.ofSeconds(3)); // 만료시간은 우선 3초로
        hotArticleListRepository.add(2L, time, 3L, limit, Duration.ofSeconds(3));
        hotArticleListRepository.add(3L, time, 1L, limit, Duration.ofSeconds(3));
        hotArticleListRepository.add(4L, time, 5L, limit, Duration.ofSeconds(3));
        hotArticleListRepository.add(5L, time, 4L, limit, Duration.ofSeconds(3));

        // then
        List<Long> articleIds = hotArticleListRepository.readAll("20240724");
        // 사이즈가 limit개만큼 만들어져있을거임
        assertThat(articleIds).hasSize(Long.valueOf(limit).intValue()); // 리미트에 대한 사이즈 검증
        assertThat(articleIds.get(0)).isEqualTo(4L); // 가장 점수가 높은 데이터
        assertThat(articleIds.get(1)).isEqualTo(5L);
        assertThat(articleIds.get(2)).isEqualTo(2L);

        // TTL을 3초로 했으니, 5초 후에는 위의 redis 데이터가 삭제되어야함. 데이터가 사라져있어야함.
        TimeUnit.SECONDS.sleep(5);
        assertThat(hotArticleListRepository.readAll("20240724")).isEmpty(); // 비어있어야 정상.

        /**
         * 출력 로그
         * [HotArticleListRepository.readAll] articleId = 4, score = 5.0
         * [HotArticleListRepository.readAll] articleId = 5, score = 4.0
         * [HotArticleListRepository.readAll] articleId = 2, score = 3.0
         */
    }
}