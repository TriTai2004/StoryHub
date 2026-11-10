package story.feature.post.filter;

import java.time.Instant;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;

/** Named filters combine with AND; keyword matches content, username or place name. */
public record PostFilter(
        String keyword,
        String content,
        String username,
        String placeName,
        UUID authorId,
        UUID placeId,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo) {}
