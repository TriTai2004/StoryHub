package story.feature.post;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import story.config.CustomUserDetails;
import story.exception.AppException;
import story.feature.post.dto.req.CreatePostRequest;
import story.feature.post.dto.req.UpdatePostRequest;
import story.feature.post.model.Post;
import story.feature.post.repository.PostRepository;
import story.feature.post.services.impl.PostServiceImpl;
import story.feature.post.services.service.IPostRevisionService;
import story.feature.user.model.User;
import story.feature.user.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PostServiceImplTest {
    private final PostRepository posts = mock(PostRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final IPostRevisionService revisions = mock(IPostRevisionService.class);
    private final PostServiceImpl service = new PostServiceImpl(posts, users, revisions);

    @AfterEach
    void cleanup() { SecurityContextHolder.clearContext(); }

    private User login() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setStatus(User.Status.ACTIVE);
        var principal = new CustomUserDetails(user.getId(), "test@example.com", "hash", User.Status.ACTIVE, List.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        return user;
    }

    private Post post(User author) {
        Post post = new Post();
        post.setId(UUID.randomUUID());
        post.setAuthor(author);
        post.setContent("Original");
        when(posts.findById(post.getId())).thenReturn(Optional.of(post));
        when(posts.findByIdForUpdate(post.getId())).thenReturn(Optional.of(post));
        return post;
    }

    @Test
    void createUsesAuthenticatedAuthorAndDefaultsToPublic() {
        User user = login();
        when(posts.saveAndFlush(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var result = service.create(new CreatePostRequest(" Hello ", null));
        assertEquals(user.getId(), result.authorId());
        assertEquals("Hello", result.content());
        assertEquals(Post.Visibility.PUBLIC, result.visibility());
        verify(revisions).saveVersion(any(Post.class), same(user));
    }

    @Test
    void anotherUserCannotUpdateOrDeletePost() {
        login();
        User author = new User();
        author.setId(UUID.randomUUID());
        Post post = post(author);
        assertThrows(AppException.class, () -> service.update(post.getId(), new UpdatePostRequest("Changed", null)));
        assertThrows(AppException.class, () -> service.delete(post.getId()));
        verify(posts, never()).saveAndFlush(any());
        verify(posts, never()).delete(any(Post.class));
        verifyNoInteractions(revisions);
    }

    @Test
    void privatePostIsOnlyReadableByOwner() {
        User author = login();
        Post post = post(author);
        post.setVisibility(Post.Visibility.PRIVATE);
        assertEquals(post.getId(), service.getById(post.getId()).id());
        SecurityContextHolder.clearContext();
        assertThrows(AppException.class, () -> service.getById(post.getId()));
    }

    @Test
    void updatePreservesOmittedFieldsAndRejectsBlankContent() {
        Post post = post(login());
        when(posts.saveAndFlush(post)).thenReturn(post);
        var result = service.update(post.getId(), new UpdatePostRequest(null, Post.Visibility.PRIVATE));
        assertEquals("Original", result.content());
        assertEquals(Post.Visibility.PRIVATE, result.visibility());
        verify(revisions).saveVersion(post, post.getAuthor());
        assertThrows(AppException.class, () -> service.update(post.getId(), new UpdatePostRequest(" ", null)));
    }

    @Test
    void ownerCanDelete() {
        Post post = post(login());
        service.delete(post.getId());
        var order = inOrder(revisions, posts);
        order.verify(revisions).deleteVersions(post);
        order.verify(posts).delete(post);
        verify(posts).delete(post);
        verify(posts).flush();
    }

    @Test
    void listUsesSpecificationAndValidatesPagination() {
        when(posts.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty());
        service.getAll(null, PageRequest.of(0, 20));
        verify(posts).findAll(any(org.springframework.data.jpa.domain.Specification.class), argThat((Pageable page) ->
                page.getPageSize() == 20 && page.getSort().getOrderFor("id") != null));
        assertThrows(AppException.class, () -> service.getAll(null, Pageable.unpaged()));
        assertThrows(AppException.class, () -> service.getAll(null, PageRequest.of(0, 101)));
        var filter = new story.feature.post.filter.PostFilter(null, null, null, null, null, null,
                java.time.Instant.parse("2026-11-10T00:00:00Z"), java.time.Instant.parse("2026-11-01T00:00:00Z"));
        assertThrows(AppException.class, () -> service.getAll(filter, PageRequest.of(0, 20)));
    }
}

