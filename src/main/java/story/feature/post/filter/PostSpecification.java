package story.feature.post.filter;

import java.util.ArrayList;
import java.util.Locale;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import story.exception.AppException;
import story.exception.ErrorCode;
import story.feature.post.model.Post;
import story.feature.user.model.User;

public final class PostSpecification {
    private PostSpecification() {}

    public static Specification<Post> from(PostFilter filter) {
        if (filter != null && filter.createdFrom() != null && filter.createdTo() != null
                && filter.createdFrom().isAfter(filter.createdTo())) {
            throw new AppException(ErrorCode.BAD_REQUEST);
        }
        return (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            var author = root.join("author");
            predicates.add(cb.equal(root.get("visibility"), Post.Visibility.PUBLIC));
            predicates.add(cb.equal(root.get("moderationStatus"), Post.ModerationStatus.VISIBLE));
            predicates.add(cb.equal(author.get("status"), User.Status.ACTIVE));
            if (filter != null) {
                String keyword = pattern(filter.keyword());
                String content = pattern(filter.content());
                String username = pattern(filter.username());
                String placeName = pattern(filter.placeName());
                if (content != null) predicates.add(cb.like(cb.lower(root.get("content")), content, '!'));
                if (username != null) predicates.add(cb.like(cb.lower(author.get("username")), username, '!'));
                if (keyword != null || placeName != null || filter.placeId() != null) {
                    var place = root.join("place", JoinType.LEFT);
                    if (keyword != null) predicates.add(cb.or(
                            cb.like(cb.lower(root.get("content")), keyword, '!'),
                            cb.like(cb.lower(author.get("username")), keyword, '!'),
                            cb.like(cb.lower(place.get("name")), keyword, '!')));
                    if (placeName != null) predicates.add(cb.like(cb.lower(place.get("name")), placeName, '!'));
                    if (filter.placeId() != null) predicates.add(cb.equal(place.get("id"), filter.placeId()));
                }
                if (filter.authorId() != null) predicates.add(cb.equal(author.get("id"), filter.authorId()));
                if (filter.createdFrom() != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.createdFrom()));
                if (filter.createdTo() != null) predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.createdTo()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String pattern(String value) {
        if (value == null || value.isBlank()) return null;
        return "%" + value.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
