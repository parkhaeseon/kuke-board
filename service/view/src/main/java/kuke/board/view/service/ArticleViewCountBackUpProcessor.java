package kuke.board.view.service;

import kuke.board.common.event.EventType;
import kuke.board.common.event.payload.ArticleViewedEventPayload;
import kuke.board.common.outboxmessagerelay.OutboxEventPublisher;
import kuke.board.view.entity.ArticleViewCount;
import kuke.board.view.repository.ArticleViewCountBackUpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ArticleViewCountBackUpProcessor {
    private final ArticleViewCountBackUpRepository articleViewCountBackUpRepository;

    // [2025.05.06]
    // [Transactional Outbox 모듈 적용] 강의 약 11분 50분 경
    // 게시글이 생성, 수정, 삭제될 때 이벤트를 발행해줘야함.(보내줘야함)
    private final OutboxEventPublisher outboxEventPublisher;
    // 이벤트가 전송되면, messageRelay가 이벤트를 받고, 트랜잭션이 commit 되기 전에, outboxRepository를 통해서, Mysql에 저장.
    // commit되면 카프카로 전송한 후에 mysql에서 제거.
    // 참고 소스코드 : MessageRelay.java

    @Transactional
    public void backUp(Long articleId, Long viewCount) {
        int result = articleViewCountBackUpRepository.updateViewCount(articleId, viewCount);
        if(result == 0) {
            articleViewCountBackUpRepository.findById(articleId)
                    .ifPresentOrElse(ignore -> {},
                            // 두번째 람다는 데이터가 없을 때 처리
                        () -> articleViewCountBackUpRepository.save(
                                ArticleViewCount.init(articleId, viewCount)
                        )
                    );
        }


        // 2025.05.06 backup하는 시점에 이벤트 발행
        outboxEventPublisher.publish(
                EventType.ARTICLE_VIEWED,
                ArticleViewedEventPayload.builder()
                        .articleId(articleId)
                        .articleViewCount(viewCount)
                        .build(),
                articleId
        );
    }
}
