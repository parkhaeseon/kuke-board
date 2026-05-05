package kuke.board.article;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@EntityScan(basePackages = "kuke.board")
@SpringBootApplication
@EnableJpaRepositories(basePackages = "kuke.board")
public class ArticleApplication {
    public static void main(String[] args) {
        SpringApplication.run(ArticleApplication.class, args);

        /**
         * [Transactional Outbox 모듈 적용] 강의 약 2분 40초
         *
         * @EntityScan(basePackages = "kuke.board")
         * @EnableJpaRepositories(basePackages = "kuke.board")
         * 위의 2개 어노테이션 없이 ArticleApplication을 Run하면 아래와 같은 오류가 뜬다.
         * -> 추가하면 관련 repository랑 entity 파일들도 scan 범위에 포함됨.
         *
         * 오류원인 : outboxRepository를 scan하지 못 함
         * Consider defining a bean of type 'kuke.board.common.outboxmessagerelay.OutboxRepository' in your configuration.
         */
    }
}