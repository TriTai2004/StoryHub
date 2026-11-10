package story.feature.post.services.impl;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import story.common.dto.PageResponse;
import story.config.CustomUserDetails;
import story.exception.AppException;
import story.exception.ErrorCode;
import story.feature.post.dto.res.PostRevisionResponse;
import story.feature.post.model.PostRevision;
import story.feature.post.model.PostRevisionImage;
import story.feature.post.repository.PostRepository;
import story.feature.post.repository.PostRevisionRepository;
import story.feature.post.repository.PostRevisionImageRepository;
import story.feature.post.services.service.IPostRevisionQueryService;
import story.feature.user.model.User;
import story.feature.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostRevisionQueryServiceImpl implements IPostRevisionQueryService {
    private final PostRepository postRepository;
    private final PostRevisionRepository revisionRepository;
    private final PostRevisionImageRepository imageRepository;
    private final UserRepository userRepository;

    @Override
    public PageResponse<PostRevisionResponse> getByPostId(UUID postId, Pageable pageable) {
        requireAdmin();
        if (postId == null || pageable == null || pageable.isUnpaged() || pageable.getPageSize() > 100
                || pageable.getOffset() > Integer.MAX_VALUE) throw new AppException(ErrorCode.BAD_REQUEST);
        for (Sort.Order order : pageable.getSort()) {
            if (!order.getProperty().equals("versionNo") && !order.getProperty().equals("createdAt")) {
                throw new AppException(ErrorCode.BAD_REQUEST);
            }
        }
        if (!postRepository.existsById(postId)) throw new AppException(ErrorCode.NOT_FOUND);
        Sort sort = pageable.getSort();
        if (sort.getOrderFor("versionNo") == null) sort = sort.and(Sort.by(Sort.Direction.DESC, "versionNo"));
        var revisions = revisionRepository.findByPost_Id(postId,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort));
        var ids = revisions.stream().map(PostRevision::getId).toList();
        Map<UUID, List<PostRevisionImage>> images = ids.isEmpty() ? Map.of()
                : imageRepository.findByRevision_IdInOrderBySortOrderAsc(ids).stream()
                    .collect(Collectors.groupingBy(image -> image.getRevision().getId()));
        return PageResponse.from(revisions.map(revision -> new PostRevisionResponse(
                revision.getId(), postId, revision.getVersionNo(), revision.getEditor().getId(),
                revision.getContentSnapshot(), revision.getVisibilitySnapshot(), revision.getPlaceIdSnapshot(),
                revision.getPlaceNameSnapshot(), List.copyOf(revision.getHashtagsSnapshot()),
                images.getOrDefault(revision.getId(), List.of()).stream().map(image ->
                        new PostRevisionResponse.ImageSnapshot(image.getStorageKeySnapshot(), image.getSortOrder())).toList(),
                revision.getCreatedAt())));
    }

    private void requireAdmin() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        User user = userRepository.findById(principal.getId())
                .filter(account -> account.getStatus() == User.Status.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));
        if (user.getRole() != User.Role.ADMIN) throw new AppException(ErrorCode.FORBIDDEN);
    }
}
