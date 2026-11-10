package story.feature.post.services.impl;

import story.feature.post.filter.PostSpecification;

import story.feature.post.filter.PostFilter;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import story.common.dto.PageResponse;
import story.config.CustomUserDetails;
import story.exception.AppException;
import story.exception.ErrorCode;
import story.feature.post.dto.req.CreatePostRequest;
import story.feature.post.dto.req.UpdatePostRequest;
import story.feature.post.dto.res.PostResponse;
import story.feature.post.model.Post;
import story.feature.post.repository.PostRepository;
import story.feature.post.services.service.IPostService;
import story.feature.post.services.service.IPostRevisionService;
import story.feature.user.model.User;
import story.feature.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostServiceImpl implements IPostService {
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final IPostRevisionService postRevisionService;

    @Override
    @Transactional
    public PostResponse create(CreatePostRequest request) {
        if (request == null) throw new AppException(ErrorCode.BAD_REQUEST);
        Post post = new Post();
        post.setAuthor(currentUser());
        post.setContent(validateContent(request.content()));
        if (request.visibility() != null) post.setVisibility(request.visibility());
        Post saved = postRepository.saveAndFlush(post);
        postRevisionService.saveVersion(saved, saved.getAuthor());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PostResponse update(UUID id, UpdatePostRequest request) {
        if (request == null) throw new AppException(ErrorCode.BAD_REQUEST);
        Post post = ownedPost(id);
        if (request.content() != null) post.setContent(validateContent(request.content()));
        if (request.visibility() != null) post.setVisibility(request.visibility());
        Post saved = postRepository.saveAndFlush(post);
        postRevisionService.saveVersion(saved, saved.getAuthor());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Post post = ownedPost(id);
        postRevisionService.deleteVersions(post);
        postRepository.delete(post);
        postRepository.flush();
    }

    @Override
    public PostResponse getById(UUID id) {
        Post post = findPost(id);
        boolean isPublic = post.getVisibility() == Post.Visibility.PUBLIC
                && post.getModerationStatus() == Post.ModerationStatus.VISIBLE
                && post.getAuthor().getStatus() == User.Status.ACTIVE;
        if (!isPublic) {
            UUID viewerId = authenticatedId();
            if (viewerId == null || !viewerId.equals(post.getAuthor().getId())
                    || post.getAuthor().getStatus() != User.Status.ACTIVE) {
                throw new AppException(ErrorCode.NOT_FOUND);
            }
        }
        return toResponse(post);
    }

    @Override
    public PageResponse<PostResponse> getAll(PostFilter filter, Pageable pageable) {
        return PageResponse.from(postRepository.findAll(
                PostSpecification.from(filter), validatePageable(pageable))
                .map(this::toResponse));
    }

    private Post findPost(UUID id) {
        if (id == null) throw new AppException(ErrorCode.BAD_REQUEST);
        return postRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
    }

    private Post ownedPost(UUID id) {
        User user = currentUser();
        if (id == null) throw new AppException(ErrorCode.BAD_REQUEST);
        Post post = postRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        if (!post.getAuthor().getId().equals(user.getId())) throw new AppException(ErrorCode.FORBIDDEN);
        return post;
    }

    private UUID authenticatedId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof CustomUserDetails principal ? principal.getId() : null;
    }

    private User currentUser() {
        UUID id = authenticatedId();
        if (id == null) throw new InsufficientAuthenticationException("User is not authenticated");
        return userRepository.findById(id).filter(user -> user.getStatus() == User.Status.ACTIVE)
                .orElseThrow(() -> new InsufficientAuthenticationException("Account is not active"));
    }

    private String validateContent(String content) {
        if (content == null || content.isBlank()) throw new AppException(ErrorCode.BAD_REQUEST);
        return content.strip();
    }

    private Pageable validatePageable(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged() || pageable.getPageSize() > 100
                || pageable.getOffset() > Integer.MAX_VALUE) throw new AppException(ErrorCode.BAD_REQUEST);
        for (Sort.Order order : pageable.getSort()) {
            if (!order.getProperty().equals("createdAt") && !order.getProperty().equals("id")) {
                throw new AppException(ErrorCode.BAD_REQUEST);
            }
        }
        Sort sort = pageable.getSort().isUnsorted() ? Sort.by(Sort.Direction.DESC, "createdAt") : pageable.getSort();
        if (sort.getOrderFor("id") == null) sort = sort.and(Sort.by(Sort.Direction.DESC, "id"));
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    private PostResponse toResponse(Post post) {
        return new PostResponse(post.getId(), post.getAuthor().getId(), post.getAuthor().getUsername(),
                post.getPlace() == null ? null : post.getPlace().getId(), post.getContent(), post.getVisibility(),
                post.getModerationStatus(), post.getCreatedAt(), post.getUpdatedAt());
    }
}
