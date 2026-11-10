package story.feature.post.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import story.feature.post.model.PostRevisionImage;

public interface PostRevisionImageRepository extends JpaRepository<PostRevisionImage, UUID> {
    java.util.List<PostRevisionImage> findByRevision_IdInOrderBySortOrderAsc(java.util.Collection<UUID> revisionIds);

    @Modifying
    @Query("delete from PostRevisionImage i where i.revision.id in (select r.id from PostRevision r where r.post.id = :postId)")
    void deleteAllByPostId(@Param("postId") UUID postId);
}
