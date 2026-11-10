package story.feature.post.dto.req;

import jakarta.validation.constraints.NotBlank;
import story.feature.post.model.Post;

public record CreatePostRequest(@NotBlank String content, Post.Visibility visibility) {}
