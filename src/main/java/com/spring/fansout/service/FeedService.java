package com.spring.fansout.service;


import com.spring.fansout.dto.FeedCursor;
import com.spring.fansout.dto.FeedSlice;
import com.spring.fansout.dto.NormalizedFeedSliceResult;
import com.spring.fansout.dto.VisibleAuthors;
import com.spring.fansout.enums.TimelineMode;
import com.spring.fansout.exception.ObjectNotFoundException;
import com.spring.fansout.models.FollowRelation;
import com.spring.fansout.models.Post;
import com.spring.fansout.models.User;
import com.spring.fansout.repository.FollowRelationRepository;
import com.spring.fansout.repository.PostRepository;
import com.spring.fansout.repository.UserRepository;
import com.spring.fansout.response.FeedItemResponse;
import com.spring.fansout.response.TimelinePageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = {
        Exception.class,
        RuntimeException.class
}, readOnly = true)
@Slf4j
public class FeedService  {

    private final UserRepository userRepository;
    private final FeedMetricsService feedMetricsService;
    private final FollowRelationRepository followRelationRepository;
    private final PostRepository postRepository;
    private final FeedCacheService feedCacheService;

    private VisibleAuthors getVisibleAuthors(User viewer){
        List<FollowRelation> followRelations = followRelationRepository.findByFollower_Id(viewer.getId());

        Set<String> allAuthorIds = new LinkedHashSet<>();
        Set<String> hotAuthorIds = new LinkedHashSet<>();
        Set<String> nonHotAuthorIds = new LinkedHashSet<>();

        allAuthorIds.add(viewer.getId());

        if(viewer.getHotUser() == true){
            hotAuthorIds.add(viewer.getId());
        }
        else{
            nonHotAuthorIds.add(viewer.getId());
        }

        for (FollowRelation relation : followRelations){
            User author = relation.getTargetUser();
            allAuthorIds.add(author.getId());
            if(author.getHotUser() == true){
                hotAuthorIds.add(author.getId());
            }
            else{
                nonHotAuthorIds.add(author.getId());
            }
        }

        return new VisibleAuthors(allAuthorIds, hotAuthorIds, nonHotAuthorIds);

    }

    private Optional<FeedSlice> adaptCacheFirstPage(Optional<TimelinePageResponse> cachedPage, Integer pageSize) {
        if (cachedPage.isEmpty()) {
            return Optional.empty();
        }

        TimelinePageResponse cachedPageResponse = cachedPage.get();
        if(cachedPageResponse.getItems().size() < pageSize && cachedPageResponse.getNextCursor() != null){
            return Optional.empty();
        }

        List<FeedItemResponse> itemResponses = cachedPageResponse.getItems().subList(0, pageSize);
        FeedSlice slice = new FeedSlice(itemResponses, cachedPageResponse.getTotalItems() > itemResponses.size());
        return Optional.of(slice);
    }

    private Optional<FeedSlice> getCachedNormalHomeFeedSlice(String userId, FeedCursor pageCursor, Integer pageSize) {
        if (pageCursor == null){
            feedMetricsService.recordHomeFeedCacheLookup("bypass_cursor");
            return Optional.empty();
        }

        if (pageSize > FeedCacheService.DEFAULT_PAGE_SIZE){
            feedMetricsService.recordHomeFeedCacheLookup("bypass_page_size");
            return Optional.empty();
        }

        Optional<TimelinePageResponse> cachedPage = feedCacheService.getHomeFeed(userId);

        if (cachedPage.isEmpty()){
            feedMetricsService.recordHomeFeedCacheLookup("miss");
            return Optional.empty();
        }

        Optional<FeedSlice> adapted = adaptCacheFirstPage(cachedPage, pageSize);
        feedMetricsService.recordHomeFeedCacheLookup(adapted.isPresent() ? "hit" : "incomplete");
        return adapted;
    }

    private FeedItemResponse toFeedItem(Post post, String viewerId, Set<String> visibleAuthorIds) {
        //TODO: implement toFeedItem
        return new FeedItemResponse();
    }


    private List<Post> fetchHomeFeedPosts(Set<String> authorIds, FeedCursor pageCursor, int fetchSize) {
        PageRequest pageRequest = PageRequest.of(0, fetchSize);
        if(pageCursor == null){
            return postRepository.findByAuthor_IdInOrderByCreatedAtDescIdDesc(authorIds, pageRequest);
        }
        return postRepository.findHomeFeedPageAfterCursor(authorIds, pageCursor.getFeedCreatedAt(), pageCursor.getPostId(), pageRequest);
    }



    private FeedSlice buildFeedSlice(List<Post> posts, Integer pageSize, String userId, Set<String> visibleAuthorIds) {
        Boolean hasMore = posts.size() > pageSize;
        List<Post> pagePosts = hasMore ? posts.subList(0, pageSize) : posts;
        List<FeedItemResponse> pageItems = pagePosts.stream().map(post -> toFeedItem(post, userId, visibleAuthorIds)).toList();
        return new FeedSlice(pageItems, hasMore);
    }


    private NormalizedFeedSliceResult getNormalHomeFeedsSlice(String userId, Set<String> nonHotAuthorIds, FeedCursor pageCursor, Integer pageSize) {
        if(nonHotAuthorIds.isEmpty()){
            FeedSlice slice = new FeedSlice(List.of(), false);
            return new NormalizedFeedSliceResult(slice, "empty_non_hot");
        }

        Optional<FeedSlice> cachedSlice = getCachedNormalHomeFeedSlice(userId, pageCursor, pageSize);

        if(cachedSlice.isPresent()){
            return new NormalizedFeedSliceResult(cachedSlice.get(), "hit");
        }

        List<Post> posts = fetchHomeFeedPosts(nonHotAuthorIds, pageCursor, pageSize + 1);

        FeedSlice slice = buildFeedSlice(posts, pageSize, userId, nonHotAuthorIds);

        if(pageCursor == null || pageSize.equals(FeedCacheService.DEFAULT_PAGE_SIZE)){
            TimelinePageResponse tpResponse = new TimelinePageResponse(
                    userId,
                    TimelineMode.HOME,
                    Math.toIntExact(postRepository.countByAuthor_IdIn(nonHotAuthorIds)),
                    slice.getItems(),
                    slice.getHasMore() == true && !slice.getItems().isEmpty()
                            ? FeedCursorCodec.encode(
                            slice.getItems().getLast()
                    )
                            : null
            );

            feedCacheService.cacheHomeFeed(tpResponse);
        }

        return new NormalizedFeedSliceResult(slice, "miss");
    }

    private TimelinePageResponse getHomeFeed(String userId, String cursor, Integer limit){
        long startAtNanos = feedMetricsService.startTimer();
        Integer pageSize = normalizeLimit(limit);

        feedMetricsService.recordHomeFeedRequestPageSize(limit, pageSize);

        try{
            User viewer = userRepository.findById(userId)
                    .orElseThrow(() -> new ObjectNotFoundException("User not found with id: " + userId));
            FeedCursor pageCursor = FeedCursorCodec.parse(cursor);

            VisibleAuthors visibleAuthors = getVisibleAuthors(viewer);

            NormalizedFeedSliceResult feedSliceResult = getNormalHomeFeedsSlice(viewer.getId(), visibleAuthors.getNonHotAuthorIds(), pageCursor, pageSize);

            return new TimelinePageResponse();


        } catch (ResponseStatusException e) {
            feedMetricsService.recordServiceErrors("get_home_feed", e.getStatusCode().toString());
            throw e;
        }

    }

    private Integer normalizeLimit(Integer limit) {
        if(limit <= 10){
            return FeedCacheService.DEFAULT_PAGE_SIZE;
        }

        return Math.min(limit, 20);
    }

}
