package story.feature.post.controllers;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import story.common.dto.ApiResponse;
import story.common.dto.PageResponse;
import story.feature.post.dto.res.PostRevisionResponse;
import story.feature.post.services.service.IPostRevisionQueryService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/posts")
public class PostRevisionController {
    private final IPostRevisionQueryService revisionQueryService;

    @GetMapping("/{postId}/revisions")
    public ResponseEntity<ApiResponse<PageResponse<PostRevisionResponse>>> getByPostId(@PathVariable UUID postId,
            @PageableDefault(size = 20, sort = "versionNo", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(revisionQueryService.getByPostId(postId, pageable)));
    }
}
