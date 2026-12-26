package com.spring.fansout.service;


import com.spring.fansout.dto.*;
import com.spring.fansout.enums.PostCreationStatus;
import com.spring.fansout.enums.TimelineMode;
import com.spring.fansout.exception.BadRequestException;
import com.spring.fansout.exception.ObjectNotFoundException;
import com.spring.fansout.mapper.PostMapper;
import com.spring.fansout.mapper.UserMapper;
import com.spring.fansout.models.*;
import com.spring.fansout.repository.FollowRelationRepository;
import com.spring.fansout.repository.PostCreationRequestRepository;
import com.spring.fansout.repository.PostRepository;
import com.spring.fansout.repository.UserRepository;
import com.spring.fansout.request.CreatePostRequest;
import com.spring.fansout.response.*;
import jakarta.persistence.PrePersist;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = {
        Exception.class,
        RuntimeException.class
}, readOnly = true)
@Slf4j
public class FeedService  {

    private static final Comparator<FeedItemResponse> FEED_ORDER = Comparator
            .comparing(FeedItemResponse::getCreatedAt)
            .thenComparing(FeedItemResponse::getPostId).reversed();

    private final UserRepository userRepository;
    private final FeedMetricsService feedMetricsService;
    private final FollowRelationRepository followRelationRepository;
    private final PostRepository postRepository;
    private final FeedCacheService feedCacheService;
    private final PostCreationRequestRepository postCreationRequestRepository;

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

        User author = post.getAuthor();

        double freshnessWindow = 600.0;
        Double recencyScore = 1.0 - Duration.between(post.getPostCreatedAt(), Instant.now()).toMinutes() / freshnessWindow;

        double hotUserPenalty = author.getHotUser() == true ? 0.15 : 0.0;

        Double affinityBoost = visibleAuthorIds.contains(author.getId()) && viewerId.equals(author.getId()) ? 0.0 : 0.2;

        Double rankingScore = Math.round((recencyScore + affinityBoost - hotUserPenalty) * 100.0) / 100.0;

        String deliveryStrategy = author.getHotUser() ? "hybrid-pull" : "fan-out-on-write";

        String rankingReason = author.getHotUser() ? "Hot-user content is blended with a pull based bias to reduce write amplifications" :
                "Recent content from followed accounts is promoted for freshness and affinity";


        return new FeedItemResponse(
                post.getId(),
                author.getId(),
                author.getHandle(),
                author.getFullName(),
                post.getContent(),
                post.getPostCreatedAt(),
                rankingScore,
                deliveryStrategy,
                rankingReason
        );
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

    private FeedSlice getHotHomeFeedSlice(String userId,  Set<String> hotAuthorIds, FeedCursor pageCursor, Integer pageSize) {
        if(hotAuthorIds.isEmpty()){
            return new FeedSlice(List.of(), false);
        }

        List<Post> posts = fetchHomeFeedPosts(hotAuthorIds, pageCursor, pageSize + 1);
        return buildFeedSlice(posts, pageSize, userId, hotAuthorIds);
    }

    private String determineMergeMode(FeedSlice normalSlice, FeedSlice hotSlice) {
        boolean hasNormal = !normalSlice.getItems().isEmpty();
        boolean hasHot = !hotSlice.getItems().isEmpty();

        if (hasNormal && hasHot) {
            return "mixed";
        }

        if (hasNormal) {
            return "normal_only";
        }

        if (hasHot) {
            return "hot_only";
        }

        return "empty";
    }

    private TimelinePageResponse mergeHomeFeedSlices(String userId, Integer totalItems, Integer pageSize, FeedSlice normalSlice, FeedSlice hotSlice) {
        List<FeedItemResponse> mergedItems = new ArrayList<>(pageSize + 1);

        int normalIndex = 0;
        int hotIndex = 0;
        int normalItemsUsed = 0;
        int hotItemsUsed = 0;

        while (mergedItems.size() < pageSize + 1
                && (normalIndex < normalSlice.getItems().size() ||
                hotIndex < hotSlice.getItems().size())
        ) {

            FeedItemResponse nextNormal = normalIndex < normalSlice.getItems().size()
                    ? normalSlice.getItems().get(normalIndex) : null;

            FeedItemResponse nextHot = hotIndex < hotSlice.getItems().size()
                    ? hotSlice.getItems().get(hotIndex) : null;

            /*
            compare(a, b)
            returns:
            - -ve => a should come before b
            -   0 => they are equal in sort order
            - +ve => a should come after b

             */
            if (nextHot == null || (nextNormal != null && FEED_ORDER.compare(nextNormal, nextHot) <= 0)) {
                mergedItems.add(nextNormal);
                normalIndex++;
                normalItemsUsed++;
            } else {
                mergedItems.add(nextHot);
                hotIndex++;
                hotItemsUsed++;
            }
        }

        boolean hasMore = mergedItems.size() > pageSize
                || normalIndex < normalSlice.getItems().size()
                || hotIndex < hotSlice.getItems().size()
                || normalSlice.getHasMore()
                || hotSlice.getHasMore();

        List<FeedItemResponse> pageItems = mergedItems.size() > pageSize ? mergedItems.subList(0, pageSize)
                : mergedItems;

        String nextCursor = hasMore && !pageItems.isEmpty()
                ? FeedCursorCodec.encode(pageItems.getLast())
                : null;

        feedMetricsService.recordHomeFeedMerge(determineMergeMode(normalSlice, hotSlice),
                normalItemsUsed, hotItemsUsed);

        return new TimelinePageResponse(
                userId,
                TimelineMode.HOME,
                totalItems,
                pageItems,
                nextCursor
        );
    }

    private List<Post> fetchUserFeedPosts(String userId, FeedCursor pageCursor, int fetchSize) {
        PageRequest pageRequest = PageRequest.of(0, fetchSize);
        if (pageCursor == null) {
            return postRepository.findByAuthor_IdOrderByCreatedAtDescIdDesc(userId, pageRequest);
        }

        return postRepository.findUserFeedPageAfterCursor(userId, pageCursor.getFeedCreatedAt(), pageCursor.getPostId(),
                pageRequest);

    }

    private TimelinePageResponse buildTimelinePage(String timelineOwnerId, TimelineMode mode,
                                                   List<Post> posts, int totalItems, int pageSize) {
        boolean hasMore = posts.size() > pageSize;
        List<Post> pagePosts = hasMore ? posts.subList(0, pageSize) : posts;

        List<FeedItemResponse> pageItems = pagePosts.stream()
                .map(post -> toFeedItem(post, timelineOwnerId, Set.of(timelineOwnerId)))
                .toList();

        String nextCursor = hasMore && !pageItems.isEmpty()
                ? FeedCursorCodec.encode(pageItems.getLast())
                : null;

        return new TimelinePageResponse(timelineOwnerId, mode, totalItems, pageItems, nextCursor);
    }

    private void validateFollowRequest(String followerId, String targetUserId){
        if(followerId.equals(targetUserId)){
            throw new BadRequestException("A user cannot follow themselves");
        }

        if(!userRepository.existsById(followerId)){
            throw new ObjectNotFoundException("Follower user not found with id: " + followerId);
        }

        if(!userRepository.existsById(targetUserId)){
            throw new ObjectNotFoundException("Target user not found with id: " + targetUserId);
        }
    }

    private String hashCreateRequest(String authorId, String normalizedContent){
        MessageDigest digest;
        try{
            digest = MessageDigest.getInstance("SHA-256");
        }
        catch (NoSuchAlgorithmException e){
            throw new BadRequestException("SHA-256 should be available" + e);
        }

        byte[] hash = digest.digest((authorId + "\n" + normalizedContent).getBytes(StandardCharsets.UTF_8));
        // 4byte => 4 * 8 bits

        // 4 bits, 4bits, 4 bits, 4bits,4 bits, 4bits,4 bits, 4bits

        StringBuilder builder = new StringBuilder(hash.length * 2);
        for (byte hashByte : hash) {
            builder.append(String.format("%02x", hashByte));
        }

        return builder.toString();
    }

    private IdempotencyPostAttempt resolveCreatePostAttempt(
            String authorId,
            String idempotencyKey,
            String requestHash
    ){
        Optional<PostCreationRequest> existingRequest = postCreationRequestRepository
                .findByUserIdAndIdempotencyKey(authorId, idempotencyKey);

        if (existingRequest.isPresent()) {
            if (!existingRequest.get().getRequestHash().equals(requestHash)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key has already been used with a different request"
                );
            }
            return new IdempotencyPostAttempt(
                    Optional.of(existingRequest.get()),
                    Optional.empty(),
                    false
            );
        }

        try{
            PostCreationRequest entity = new PostCreationRequest(authorId, idempotencyKey, requestHash);
            postCreationRequestRepository.saveAndFlush(entity);
            return new IdempotencyPostAttempt(
                    Optional.of(entity),
                    Optional.empty(),
                    false
            );
        }
        catch (DataIntegrityViolationException e){
            PostCreationRequest existing = postCreationRequestRepository
                    .findByUserIdAndIdempotencyKey(authorId, idempotencyKey)
                    .orElseThrow(() -> e);

            if (!existing.getRequestHash().equals(requestHash)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key has already been used with a different request"
                );
            }
            return new IdempotencyPostAttempt(
                    Optional.of(existing),
                    Optional.empty(),
                    false
            );
        }

    }



    public List<UserDTO> getUsers() {
        return userRepository.findAll(Sort.by("id")).stream()
                .map(UserMapper::mapToUserDTO)
                .toList();
    }


    public TimelinePageResponse getHomeFeed(String userId, String cursor, Integer limit){
        long startedAtNanos = feedMetricsService.startTimer();
        Integer pageSize = normalizeLimit(limit);

        feedMetricsService.recordHomeFeedRequestPageSize(limit, pageSize);

        try{
            User viewer = userRepository.findById(userId)
                    .orElseThrow(() -> new ObjectNotFoundException("User not found with id: " + userId));
            FeedCursor pageCursor = FeedCursorCodec.parse(cursor);

            VisibleAuthors visibleAuthors = getVisibleAuthors(viewer);

            NormalizedFeedSliceResult feedSliceResult = getNormalHomeFeedsSlice(viewer.getId(), visibleAuthors.getNonHotAuthorIds(), pageCursor, pageSize);

            FeedSlice hotSlice = getHotHomeFeedSlice(viewer.getId(), visibleAuthors.getHotAuthorIds(),
                    pageCursor, pageSize);

            int totalItems = Math.toIntExact(postRepository.countByAuthor_IdIn(visibleAuthors.getAllAuthorIds()));

            TimelinePageResponse response = mergeHomeFeedSlices(userId, totalItems, pageSize,
                    feedSliceResult.getSlice(), hotSlice);

            feedMetricsService.recordHomeFeedRequest(startedAtNanos, feedSliceResult.getCacheOutcome(),
                    determineMergeMode(feedSliceResult.getSlice(), hotSlice),
                    response.getNextCursor() != null,
                    response.getItems().size()
            );
            return response;


        } catch (ResponseStatusException e) {
            feedMetricsService.recordServiceErrors("get_home_feed", e.getStatusCode().toString());
            throw e;
        }

    }


    public TimelinePageResponse getUserFeed(String userId, String cursor, Integer limit){
        long startedAtNanos = feedMetricsService.startTimer();
        Integer pageSize = normalizeLimit(limit);

        feedMetricsService.recordUserFeedRequestPageSize(limit, pageSize);

        try{

            boolean doesUserExist = userRepository.existsById(userId);
            if (!doesUserExist) {
                throw new ObjectNotFoundException("User not found with id: " + userId);
            }

            FeedCursor pageCursor = FeedCursorCodec.parse(cursor);

            List<Post> posts = fetchUserFeedPosts(userId, pageCursor, pageSize + 1);
            int totalItems = Math.toIntExact(postRepository.countByAuthor_Id(userId));

            TimelinePageResponse response = buildTimelinePage(userId, TimelineMode.USER, posts, totalItems, pageSize);

            feedMetricsService.recordUserFeedRequest(startedAtNanos, response.getNextCursor() != null, response.getItems().size());
            return response;


        } catch (ResponseStatusException e) {
            feedMetricsService.recordServiceErrors(
                    "get_user_feed",
                    e.getStatusCode().toString()
            );
            throw e;
        }
    }


    public FollowingResponse getFollowing(String followerId){
        boolean doesUserExist = userRepository.existsById(followerId);
        if(!doesUserExist){
            throw new ObjectNotFoundException("User not found with id: " + followerId);
        }
        List<String> targetUserIds = followRelationRepository.findByFollower_Id(followerId)
                .stream().map(relation -> relation.getTargetUser().getId()).toList();
        return new FollowingResponse(followerId, targetUserIds, targetUserIds.size());
    }

    @Transactional
    public FollowResponse follow(String followerId, String targetUserId){
        Long startedAtNanos = feedMetricsService.startTimer();
        try{
            validateFollowRequest(followerId, targetUserId);

            User follower = userRepository.findById(followerId).orElseThrow(
                    () -> new ObjectNotFoundException("Follower not found with id : " + followerId)
            );

            User target = userRepository.findById(targetUserId).orElseThrow(
                    () -> new ObjectNotFoundException("Target User Id not found with id : " + targetUserId)
            );

            FollowRelationId relationId = new FollowRelationId(followerId, targetUserId);
            boolean createdRelation = false;

            if(!followRelationRepository.existsById(relationId)){
                followRelationRepository.save(new FollowRelation(follower, target));
                createdRelation = true;
            }

            feedCacheService.evictHomeFeed(followerId);
            feedMetricsService.recordFollowRequest(startedAtNanos, "follow", createdRelation);
            return new FollowResponse(followerId, targetUserId,
                    true,
                    Math.toIntExact(
                            followRelationRepository.countByFollower_Id(followerId)
                    )
            );

        } catch (ResponseStatusException e) {
            feedMetricsService.recordServiceErrors(
                    "follow", e.getStatusCode().toString()
            );
            throw e;
        }
    }

    @Transactional
    public FollowResponse unfollow(String followerId, String targetUserId){
        Long startedAtNanos = feedMetricsService.startTimer();
        try{
            validateFollowRequest(followerId, targetUserId);
            FollowRelationId relationId = new FollowRelationId(followerId, targetUserId);
            boolean relationExists = followRelationRepository.existsById(relationId);

            followRelationRepository.deleteById(relationId);
            feedCacheService.evictHomeFeed(followerId);
            feedMetricsService.recordFollowRequest(startedAtNanos, "unfollow", relationExists);
            return new FollowResponse(followerId, targetUserId,
                    false,
                    Math.toIntExact(
                            followRelationRepository.countByFollower_Id(followerId)
                    )
            );

        }
        catch (ResponseStatusException e) {
            feedMetricsService.recordServiceErrors(
                    "unfollow", e.getStatusCode().toString()
            );
            throw e;
        }
    }

    @Transactional
    public PostResponse createPost(CreatePostRequest request){
        Long startedAtNanos = feedMetricsService.startTimer();
        User author = userRepository.findById(request.getAuthorId())
                .orElseThrow(() -> new ObjectNotFoundException("Author not found"));
        String authorType = author.getHotUser() ? "hot" : "normal";

        String normalizedContent = request.getContent().trim();

        try{
            String requestHash = hashCreateRequest(request.getAuthorId(), normalizedContent);

            IdempotencyPostAttempt attempt = resolveCreatePostAttempt(
                    request.getAuthorId(), request.getIdempotencyKey(), requestHash
            );

            if (attempt.getReplayedResponse().isPresent()) {
                feedMetricsService.recordPostCreation(startedAtNanos, authorType,
                        "replay");
                return attempt.getReplayedResponse().get();
            }

            if (attempt.getIsProgress()) {
                feedMetricsService.recordPostCreation(startedAtNanos, authorType, "in_progress");
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Post creation already in progress");
            }

            Post post = postRepository.save(new Post(
                    author,
                    normalizedContent
            ));


            attempt.getRequestRecord().orElseThrow().markSucceeded(post.getId());

            feedMetricsService.recordPostCreation(startedAtNanos, authorType, "new");

            return new PostResponse(
                    post.getId(),
                    post.getAuthor().getId(),
                    post.getAuthor().getHandle(),
                    post.getAuthor().getFullName(),
                    post.getContent(),
                    post.getPostCreatedAt()
            );
        }
        catch(ResponseStatusException exception){
            if (exception.getStatusCode().equals(HttpStatus.CONFLICT)
                    && exception.getReason() != null
                    && exception.getReason().contains("Idempotency key")
            ) {
                feedMetricsService.recordPostCreation(startedAtNanos, authorType, "conflict");
            }

            feedMetricsService.recordServiceErrors("create_post", exception.getStatusCode().toString());
            throw exception;
        }
    }

    public PostDTO getPost(String postId){
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ObjectNotFoundException("Post not found with id : "+ postId));
        return PostMapper.mapToPostDTO(post);
    }

    private Integer normalizeLimit(Integer limit) {
        if(limit <= 10){
            return FeedCacheService.DEFAULT_PAGE_SIZE;
        }
        return Math.min(limit, 20);
    }

}
