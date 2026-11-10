package story.feature.post;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import story.config.CustomUserDetails;
import story.exception.AppException;
import story.feature.post.model.PostRevision;
import story.feature.post.repository.*;
import story.feature.post.services.impl.PostRevisionQueryServiceImpl;
import story.feature.user.model.User;
import story.feature.user.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PostRevisionQueryServiceImplTest {
    final PostRepository posts = mock(PostRepository.class);
    final PostRevisionRepository revisions = mock(PostRevisionRepository.class);
    final PostRevisionImageRepository images = mock(PostRevisionImageRepository.class);
    final UserRepository users = mock(UserRepository.class);
    final PostRevisionQueryServiceImpl service = new PostRevisionQueryServiceImpl(posts, revisions, images, users);
    final UUID postId = UUID.randomUUID();

    @AfterEach
    void cleanup() { SecurityContextHolder.clearContext(); }

    User login(User.Role role, User.Status status) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setRole(role);
        user.setStatus(status);
        var principal = new CustomUserDetails(user.getId(), "admin@example.com", "hash", status, List.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void anonymousCannotReadHistory() {
        assertThrows(AppException.class, () -> service.getByPostId(postId, PageRequest.of(0, 20)));
        verifyNoInteractions(posts, revisions, images);
    }

    @Test
    void regularUserCannotReadHistory() {
        login(User.Role.USER, User.Status.ACTIVE);
        assertThrows(AppException.class, () -> service.getByPostId(postId, PageRequest.of(0, 20)));
        verifyNoInteractions(posts, revisions, images);
    }

    @Test
    void bannedAdminCannotReadHistory() {
        login(User.Role.ADMIN, User.Status.BANNED);
        assertThrows(AppException.class, () -> service.getByPostId(postId, PageRequest.of(0, 20)));
        verifyNoInteractions(posts, revisions, images);
    }

    @Test
    void adminGetsRequestedPostHistoryWithDefaultOrder() {
        User admin = login(User.Role.ADMIN, User.Status.ACTIVE);
        when(posts.existsById(postId)).thenReturn(true);
        PostRevision revision = new PostRevision();
        revision.setId(UUID.randomUUID());
        revision.setVersionNo(3);
        revision.setEditor(admin);
        revision.setContentSnapshot("Historical content");
        when(revisions.findByPost_Id(eq(postId), any())).thenReturn(new PageImpl<>(List.of(revision)));
        var result = service.getByPostId(postId, PageRequest.of(0, 20));
        assertEquals(postId, result.content().getFirst().postId());
        assertEquals(3, result.content().getFirst().versionNo());
        assertEquals("Historical content", result.content().getFirst().contentSnapshot());
        verify(revisions).findByPost_Id(eq(postId), argThat(page -> page.getSort().getOrderFor("versionNo").isDescending()));
    }

    @Test
    void missingPostAndInvalidPageAreRejected() {
        login(User.Role.ADMIN, User.Status.ACTIVE);
        assertThrows(AppException.class, () -> service.getByPostId(postId, PageRequest.of(0, 20)));
        assertThrows(AppException.class, () -> service.getByPostId(postId, PageRequest.of(0, 101)));
        verifyNoInteractions(revisions, images);
    }
}
