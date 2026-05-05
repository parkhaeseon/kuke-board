package kuke.board.like.service;

import kuke.board.common.event.EventType;
import kuke.board.common.event.payload.ArticleLikedEventPayload;
import kuke.board.common.event.payload.ArticleUnlikedEventPayload;
import kuke.board.common.outboxmessagerelay.OutboxEventPublisher;
import kuke.board.common.snowflake.Snowflake;
import kuke.board.like.entity.ArticleLike;
import kuke.board.like.entity.ArticleLikeCount;
import kuke.board.like.repository.ArticleLikeCountRepository;
import kuke.board.like.repository.ArticleLikeRepository;
import kuke.board.like.service.response.ArticleLikeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ArticleLikeService {
    private final Snowflake snowflake = new Snowflake();
    private final ArticleLikeRepository articleLikeRepository;
    private final ArticleLikeCountRepository articleLikeCountRepository;

    // [2025.05.06]
    // [Transactional Outbox 모듈 적용] 강의 약 9분 경
    // 게시글이 생성, 수정, 삭제될 때 이벤트를 발행해줘야함.(보내줘야함)
    private final OutboxEventPublisher outboxEventPublisher;
    // 이벤트가 전송되면, messageRelay가 이벤트를 받고, 트랜잭션이 commit 되기 전에, outboxRepository를 통해서, Mysql에 저장.
    // commit되면 카프카로 전송한 후에 mysql에서 제거.
    // 참고 소스코드 : MessageRelay.java

    // 사용자가 이 게시글에 좋아요를 했는지 조회
    public ArticleLikeResponse read(Long articleId, Long userId) {
        return articleLikeRepository.findByArticleIdAndUserId(articleId, userId)
                .map(ArticleLikeResponse::from)
                .orElseThrow();
    }

    /**
     * 좋아요 취소 코드에서 동시성 문제가 발생할 수 있어서 노트로 추가 공유해둡니다.
     *
     * ArticleLikeService.unlikePessimisticLock1
     * ArticleLikeService.unlikePessimisticLock2
     *
     * 위 두 개의 메소드에서,
     * articleLikeRepository.findByArticleIdAndUserId(articleId, userId)
     * 쿼리가 수행됩니다.
     *
     * 동일 파라미터에 대해 데이터가 삭제되기 전까지의 모든 동시 요청은 데이터 조회를 성공하고, ifPresent 구문으로 들어가게 됩니다.
     * 그리고 JPA의 delete 메소드를 호출하는데, JPA의 delete 메소드는 조회된 엔티티가 타 트랜잭션에 의해 이미 삭제되었더라도 예외를 던지지 않습니다.
     *
     * 즉, 동시에 ifPresent로 들어간 모든 요청은 decrease를 중복으로 수행하게 됩니다.
     * 1개만 감소하면 충분한 상황인데도, 동시 요청에 의해 카운트가 중복으로 감소되는 것입니다.
     *
     * 이를 해결하려면, JPA의 delete 메소드를 사용하는 대신, 직접 DELETE 쿼리를 native query로 정의할 수 있습니다.
     * 직접 정의한 DELETE 쿼리는 영향 받은 row의 수를 반환할 수 있도록 하고,
     * 이러한 반환 값이 0이라면, 이미 다른 요청에 의해 데이터가 삭제 되었음을 의미합니다.
     *
     * 이 경우 예외를 발생시켜서 decrease 중복 수행을 방지할 수 있습니다.
     */

    /**
     * update 구문
     */
    @Transactional
    public void likePessimisticLock1(Long articleId, Long userId) {
        ArticleLike articleLike = articleLikeRepository.save(
                ArticleLike.create(
                        snowflake.nextId(),
                        articleId,
                        userId
                )
        );

        int result = articleLikeCountRepository.increase(articleId);
        if(result == 0) {
            // 최초 요청 시에는 update 되는 레코드가 없으므로, 1로 초기화한다.
            // 또 다른 초기화 방법(참고) : 트래픽이 순식간에 몰릴 수 있는 상황에는 유실될 수 있으므로,
            // 게시글 생성 시점에 미리 0으로 초기화 해둘 수도 있다.
            articleLikeCountRepository.save(
                    ArticleLikeCount.init(articleId, 1L)
            );
        }

        // [2025.05.06] 이벤트 발행. likePessimisticLock1에만 추가했음!!!!!!!! 낙관적락, 비관적락2에는 추가 X
        outboxEventPublisher.publish(
                EventType.ARTICLE_LIKED,
                ArticleLikedEventPayload.builder()
                        .articleLikeId(articleLike.getArticleLikeId())
                        .articleId(articleLike.getArticleId())
                        .userId(articleLike.getUserId())
                        .createdAt(articleLike.getCreatedAt())
                        .articleLiekCount(count(articleLike.getArticleId()))
                        .build(),
                articleLike.getArticleId() // shard key
        );
    }

    /**
     * update 구문
     */
    @Transactional
    public void unlikePessimisticLock1(Long articleId, Long userId) {
        articleLikeRepository.findByArticleIdAndUserId(articleId, userId)
                .ifPresent(articleLike -> {
                    articleLikeRepository.delete(articleLike);
                    articleLikeCountRepository.decrease(articleId);

                    // [2025.05.06] 이벤트 발행. likePessimisticLock1에만 추가했음!!!!!!!! 낙관적락, 비관적락2에는 추가 X
                    outboxEventPublisher.publish(
                            EventType.ARTICLE_UNLIKED,
                            ArticleUnlikedEventPayload.builder()
                                    .articleLikeId(articleLike.getArticleLikeId())
                                    .articleId(articleLike.getArticleId())
                                    .userId(articleLike.getUserId())
                                    .createdAt(articleLike.getCreatedAt())
                                    .articleLiekCount(count(articleLike.getArticleId()))
                                    .build(),
                            articleLike.getArticleId() // shard key
                    );
                });
    }

    /**
     * select ... for update + update
     */
    @Transactional
    public void likePessimisticLock2(Long articleId, Long userId) {
        articleLikeRepository.save(
                ArticleLike.create(
                        snowflake.nextId(),
                        articleId,
                        userId
                )
        );

        ArticleLikeCount articleLikeCount = articleLikeCountRepository.findLockedByArticleId(articleId)
                .orElseGet(() -> articleLikeCountRepository.save(
                        // 데이터가 없는 경우에 0으로 초기화
                        ArticleLikeCount.init(articleId, 0L)
                ));

        articleLikeCount.increase();
        articleLikeCountRepository.save(articleLikeCount);
    }

    /**
     * select ... for update + update
     */
    @Transactional
    public void unlikePessimisticLock2(Long articleId, Long userId) {
        articleLikeRepository.findByArticleIdAndUserId(articleId, userId)
                .ifPresent(articleLike -> {
                    articleLikeRepository.delete(articleLike);
                    ArticleLikeCount articleLikeCount = articleLikeCountRepository.findLockedByArticleId(articleId).orElseThrow();
                    articleLikeCount.decrease();
                });
    }

    @Transactional
    public void likeOptimisticLock(Long articleId, Long userId) {
        articleLikeRepository.save(
                ArticleLike.create(
                        snowflake.nextId(),
                        articleId,
                        userId
                )
        );

        ArticleLikeCount articleLikeCount = articleLikeCountRepository.findById(articleId)
                .orElseGet(() -> ArticleLikeCount.init(articleId, 0L)); // 최초 init 할 때는 데이터가 영속되지 않은 상태일 수 있음.
        articleLikeCount.increase();
        articleLikeCountRepository.save(articleLikeCount); // 그래서 save를 명시적으로 호출.
    }

    @Transactional
    public void unlikeOptimisticLock(Long articleId, Long userId) {
        articleLikeRepository.findByArticleIdAndUserId(articleId, userId)
                .ifPresent(articleLike -> {
                    articleLikeRepository.delete(articleLike);
                    ArticleLikeCount articleLikeCount = articleLikeCountRepository.findById(articleId).orElseThrow();
                    articleLikeCount.decrease();
                });
    }

    public Long count(Long articleId) {
        // 아래 주석 return은 잘못된 생각이다.
        // pk가 article_id이다. 우리는 like_count가 필요.
        //return articleLikeCountRepository.findById(articleId).stream().count();

        return articleLikeCountRepository.findById(articleId)
                .map(ArticleLikeCount::getLikeCount)
                .orElse(0L);
    }
}
