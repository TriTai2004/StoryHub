package story.feature.post.controllers;

import story.feature.post.filter.PostFilter;

import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import story.common.dto.ApiResponse;
import story.common.dto.PageResponse;
import story.feature.post.dto.req.CreatePostRequest;
import story.feature.post.dto.req.UpdatePostRequest;
import story.feature.post.dto.res.PostResponse;
import story.feature.post.services.service.IPostService;

@RestController
@RequestMapping("/api/v1/posts")
@RequiredArgsConstructor
public class PostController {
    private final IPostService postService;

    @PostMapping
    public ResponseEntity<ApiResponse<PostResponse>> create(@Valid @RequestBody CreatePostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(postService.create(request)));
    }

    @PutMapping("/{postId}")
    public ResponseEntity<ApiResponse<PostResponse>> update(@PathVariable UUID postId,
            @Valid @RequestBody UpdatePostRequest request) {
        return ResponseEntity.ok(ApiResponse.success(postService.update(postId, request)));
    }

    @DeleteMapping("/{postId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID postId) {
        postService.delete(postId);
        return ResponseEntity.ok(ApiResponse.empty());
    }

    @GetMapping("/{postId}")
    public ResponseEntity<ApiResponse<PostResponse>> getById(@PathVariable UUID postId) {
        return ResponseEntity.ok(ApiResponse.success(postService.getById(postId)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<PostResponse>>> getAll(
            @Valid @ModelAttribute PostFilter filter,
            @PageableDefault(size = 20, sort = {"createdAt", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(postService.getAll(filter, pageable)));
    }
}
