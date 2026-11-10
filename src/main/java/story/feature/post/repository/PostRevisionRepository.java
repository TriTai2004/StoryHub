package story.feature.post.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import story.feature.post.model.PostRevision;

public interface PostRevisionRepository extends JpaRepository<PostRevision, UUID> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "editor")
    org.springframework.data.domain.Page<PostRevision> findByPost_Id(UUID postId, org.springframework.data.domain.Pageable pageable);

    @Query("select coalesce(max(r.versionNo), 0) from PostRevision r where r.post.id = :postId")
    int findLatestVersionNo(@Param("postId") UUID postId);

    @Modifying
    @Query("delete from PostRevision r where r.post.id = :postId")
    void deleteAllByPostId(@Param("postId") UUID postId);
}
