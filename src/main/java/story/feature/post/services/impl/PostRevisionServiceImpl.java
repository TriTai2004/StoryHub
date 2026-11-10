package story.feature.post.services.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import story.feature.post.model.Post;
import story.feature.post.model.PostRevision;
import story.feature.post.model.PostRevisionImage;
import story.feature.post.repository.PostRepository;
import story.feature.post.repository.PostRevisionRepository;
import story.feature.post.repository.PostRevisionImageRepository;
import story.feature.post.repository.PostHashtagRepository;
import story.feature.post.repository.PostImageRepository;
import story.feature.post.services.service.IPostRevisionService;
import story.feature.user.model.User;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class PostRevisionServiceImpl implements IPostRevisionService {
    private final PostRevisionRepository revisionRepository;
    private final PostRevisionImageRepository revisionImageRepository;
    private final PostHashtagRepository hashtagRepository;
    private final PostImageRepository imageRepository;
    private final PostRepository postRepository;

    @Override
    public PostRevision saveVersion(Post post, User editor) {
        PostRevision revision = new PostRevision();
        revision.setPost(post);
        revision.setEditor(editor);
        revision.setVersionNo(Math.incrementExact(revisionRepository.findLatestVersionNo(post.getId())));
        revision.setContentSnapshot(post.getContent());
        revision.setVisibilitySnapshot(PostRevision.VisibilitySnapshot.valueOf(post.getVisibility().name()));
        if (post.getPlace() != null) {
            revision.setPlaceIdSnapshot(post.getPlace().getId());
            revision.setPlaceNameSnapshot(post.getPlace().getName());
        }
        revision.setHashtagsSnapshot(hashtagRepository
                .findByPost_IdInOrderByHashtag_NameAscHashtag_IdAsc(List.of(post.getId()))
                .stream().map(link -> link.getHashtag().getName()).toList());
        PostRevision saved = revisionRepository.saveAndFlush(revision);
        var images = imageRepository.findByPost_IdInOrderBySortOrderAsc(List.of(post.getId()))
                .stream().map(image -> {
                    PostRevisionImage snapshot = new PostRevisionImage();
                    snapshot.setRevision(saved);
                    snapshot.setStorageKeySnapshot(image.getStorageKey());
                    snapshot.setSortOrder(image.getSortOrder());
                    return snapshot;
                }).toList();
        revisionImageRepository.saveAll(images);
        post.setCurrentRevision(saved);
        postRepository.flush();
        return saved;
    }

    @Override
    public void deleteVersions(Post post) {
        post.setCurrentRevision(null);
        postRepository.flush();
        revisionImageRepository.deleteAllByPostId(post.getId());
        revisionRepository.deleteAllByPostId(post.getId());
    }
}
