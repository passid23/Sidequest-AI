package at.htl.sidequest.quest;

import at.htl.sidequest.domain.Interest;
import at.htl.sidequest.domain.QuestStatus;
import at.htl.sidequest.domain.RatingTag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestRepository extends JpaRepository<Quest, Long> {

    Optional<Quest> findByIdAndUserId(Long id, Long userId);

    Optional<Quest> findFirstByUserIdAndStatus(Long userId, QuestStatus status);

    boolean existsByUserIdAndStatus(Long userId, QuestStatus status);

    List<Quest> findByUserIdAndStatus(Long userId, QuestStatus status);

    List<Quest> findByStatusAndStartedAtBefore(QuestStatus status, Instant cutoff);

    List<Quest> findByUserIdAndAutoEndedTrueAndAutoEndNoticeShownFalseOrderByEndedAtDesc(Long userId);

    Slice<Quest> findByUserIdAndStatusInOrderByEndedAtDescIdDesc(Long userId, Collection<QuestStatus> statuses,
                                                                 Pageable pageable);

    /** Alle Orte, die in dieser Suche schon vorgeschlagen wurden. */
    @Query("select q.placeId from Quest q where q.search.id = :searchId")
    List<String> findPlaceIdsBySearch(@Param("searchId") Long searchId);

    /** Orte, die als "Ort war geschlossen" bewertet wurden. */
    @Query("select distinct q.placeId from Quest q join q.ratingTags t "
            + "where q.user.id = :userId and t = :tag and q.endedAt > :since")
    List<String> findPlaceIdsWithTagSince(@Param("userId") Long userId, @Param("tag") RatingTag tag,
                                          @Param("since") Instant since);

    /** Kategorien mit Durchschnitt >= 4 Sterne, beste zuerst. */
    @Query("select q.placeCategory from Quest q where q.user.id = :userId and q.status = :status "
            + "and q.stars is not null group by q.placeCategory having avg(q.stars) >= 4 "
            + "order by avg(q.stars) desc, count(q) desc")
    List<Interest> findFavoriteCategories(@Param("userId") Long userId, @Param("status") QuestStatus status,
                                          Pageable pageable);
}
