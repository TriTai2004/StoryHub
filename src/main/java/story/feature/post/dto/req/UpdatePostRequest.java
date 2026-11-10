package story.feature.post.dto.req;

import story.feature.post.model.Post;

/** Null fields are left unchanged. */
public record UpdatePostRequest(String content, Post.Visibility visibility) {}
