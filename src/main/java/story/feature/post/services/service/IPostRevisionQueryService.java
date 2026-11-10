package story.feature.post.services.service;

import java.util.UUID;
import org.springframework.data.domain.Pageable;
import story.common.dto.PageResponse;
import story.feature.post.dto.res.PostRevisionResponse;

public interface IPostRevisionQueryService {
    /** Only active administrators may read revision history. */
    PageResponse<PostRevisionResponse> getByPostId(UUID postId, Pageable pageable);
}
