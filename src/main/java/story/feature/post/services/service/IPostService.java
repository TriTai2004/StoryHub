package story.feature.post.services.service;

import story.feature.post.filter.PostFilter;

import java.util.UUID;
import org.springframework.data.domain.Pageable;
import story.common.dto.PageResponse;
import story.feature.post.dto.req.CreatePostRequest;
import story.feature.post.dto.req.UpdatePostRequest;
import story.feature.post.dto.res.PostResponse;

public interface IPostService {
    PostResponse create(CreatePostRequest request);
    PostResponse update(UUID id, UpdatePostRequest request);
    void delete(UUID id);
    PostResponse getById(UUID id);

    PageResponse<PostResponse> getAll(PostFilter filter, Pageable pageable);
}
