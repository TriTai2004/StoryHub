package story.feature.post.dto.res;

import java.time.Instant;
import java.util.UUID;
import story.feature.post.model.Post;

public record PostResponse(UUID id, UUID authorId, String username, UUID placeId,
        String content, Post.Visibility visibility, Post.ModerationStatus moderationStatus,
        Instant createdAt, Instant updatedAt) {}
