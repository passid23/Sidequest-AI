package at.htl.sidequest.quest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestSearchRepository extends JpaRepository<QuestSearch, Long> {

    Optional<QuestSearch> findByIdAndUserId(Long id, Long userId);
}
