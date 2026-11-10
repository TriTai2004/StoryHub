package story.feature.post.dto.res;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import story.feature.post.model.PostRevision;

public record PostRevisionResponse(UUID id, UUID postId, int versionNo, UUID editorId,
        String contentSnapshot, PostRevision.VisibilitySnapshot visibilitySnapshot,
        UUID placeIdSnapshot, String placeNameSnapshot, List<String> hashtagsSnapshot,
        List<ImageSnapshot> images, Instant createdAt) {
    public record ImageSnapshot(String storageKeySnapshot, short sortOrder) {}
}
