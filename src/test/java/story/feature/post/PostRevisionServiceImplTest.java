package story.feature.post;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import story.feature.post.model.Post;
import story.feature.post.model.PostImage;
import story.feature.post.model.PostRevision;
import story.feature.post.repository.*;
import story.feature.post.services.impl.PostRevisionServiceImpl;
import story.feature.user.model.User;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PostRevisionServiceImplTest {
    private final PostRevisionRepository revisions = mock(PostRevisionRepository.class);
    private final PostRevisionImageRepository revisionImages = mock(PostRevisionImageRepository.class);
    private final PostHashtagRepository hashtags = mock(PostHashtagRepository.class);
    private final PostImageRepository images = mock(PostImageRepository.class);
    private final PostRepository posts = mock(PostRepository.class);
    private final PostRevisionServiceImpl service = new PostRevisionServiceImpl(
            revisions, revisionImages, hashtags, images, posts);

    private Post post() {
        Post post = new Post();
        post.setId(UUID.randomUUID());
        post.setContent("First content");
        post.setAuthor(new User());
        when(revisions.saveAndFlush(any(PostRevision.class))).thenAnswer(call -> call.getArgument(0));
        return post;
    }

    @Test
    void createsFirstVersionAndKeepsPreviousSnapshotUnchangedOnUpdate() {
        Post post = post();
        when(revisions.findLatestVersionNo(post.getId())).thenReturn(0, 1);
        PostRevision first = service.saveVersion(post, post.getAuthor());
        assertEquals(1, first.getVersionNo());
        assertSame(first, post.getCurrentRevision());
        assertSame(post.getAuthor(), first.getEditor());
        post.setContent("Second content");
        post.setVisibility(Post.Visibility.PRIVATE);
        PostRevision second = service.saveVersion(post, post.getAuthor());
        assertEquals(2, second.getVersionNo());
        assertEquals("Second content", second.getContentSnapshot());
        assertEquals(PostRevision.VisibilitySnapshot.PRIVATE, second.getVisibilitySnapshot());
        assertSame(second, post.getCurrentRevision());
        assertEquals("First content", first.getContentSnapshot());
        assertEquals(PostRevision.VisibilitySnapshot.PUBLIC, first.getVisibilitySnapshot());
    }

    @Test
    void snapshotsExistingImagesAndContinuesLatestStoredVersion() {
        Post post = post();
        when(revisions.findLatestVersionNo(post.getId())).thenReturn(7);
        PostImage image = new PostImage();
        image.setStorageKey("existing-image");
        image.setSortOrder((short) 1);
        when(images.findByPost_IdInOrderBySortOrderAsc(List.of(post.getId()))).thenReturn(List.of(image));
        PostRevision revision = service.saveVersion(post, post.getAuthor());
        assertEquals(8, revision.getVersionNo());
        verify(revisionImages).saveAll(argThat(values -> {
            var snapshot = values.iterator().next();
            return snapshot.getRevision() == revision
                    && snapshot.getStorageKeySnapshot().equals("existing-image")
                    && snapshot.getSortOrder() == 1;
        }));
    }

    @Test
    void deletionClearsCurrentReferenceBeforeRemovingHistory() {
        Post post = post();
        post.setCurrentRevision(new PostRevision());
        service.deleteVersions(post);
        assertNull(post.getCurrentRevision());
        var order = inOrder(posts, revisionImages, revisions);
        order.verify(posts).flush();
        order.verify(revisionImages).deleteAllByPostId(post.getId());
        order.verify(revisions).deleteAllByPostId(post.getId());
    }
}
