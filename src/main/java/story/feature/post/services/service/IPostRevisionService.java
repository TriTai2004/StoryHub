package story.feature.post.services.service;

import story.feature.post.model.Post;
import story.feature.post.model.PostRevision;
import story.feature.user.model.User;

public interface IPostRevisionService {
    /** Requires a managed, newly inserted or write-locked post in the caller's transaction. */
    PostRevision saveVersion(Post post, User editor);

    /** Removes history before hard deletion; requires the same write lock and transaction. */
    void deleteVersions(Post post);
}
