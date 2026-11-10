package story.feature.post.repository;

import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import story.feature.post.model.Post;

public interface PostRepository extends JpaRepository<Post, UUID>, JpaSpecificationExecutor<Post> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Post p where p.id = :id")
    Optional<Post> findByIdForUpdate(@Param("id") UUID id);

    @EntityGraph(attributePaths = "author")
    Page<Post> findByAuthor_Id(UUID authorId, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Page<Post> findByAuthor_IdAndVisibilityAndModerationStatus(UUID authorId,
            Post.Visibility visibility, Post.ModerationStatus moderationStatus, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"author", "place"})
    Page<Post> findAll(Specification<Post> specification, Pageable pageable);
}
