package com.spring.fansout.service;

import com.spring.fansout.dto.FeedCursor;
import com.spring.fansout.exception.BadRequestException;
import com.spring.fansout.response.FeedItemResponse;

import java.time.Instant;
import java.util.regex.Pattern;

public class FeedCursorCodec {

    private static final String SEPARATOR = "|";
    private static final String SEPARATOR_REGEX = Pattern.quote(SEPARATOR);

    private FeedCursorCodec() {
    }

    static FeedCursor parse(String cursor){
        if(cursor == null || cursor.isEmpty()){
            return null;
        }

        String[] parts = cursor.split(SEPARATOR_REGEX, 2);
        if(parts.length != 2 || parts[1].isBlank()){
            throw new BadRequestException("Invalid cursor format");
        }

        try{
            long epocMillis = Long.parseLong(parts[0]);
            return new FeedCursor(Instant.ofEpochMilli(epocMillis), parts[1]);
        }
        catch (RuntimeException e){
            throw new BadRequestException("Invalid cursor format");
        }
    }

    static String encode(FeedItemResponse item) {
        return encode(item.getCreatedAt(), item.getPostId());
    }

    static String encode(Instant createdAt, String postId) {
        return createdAt.toEpochMilli() + SEPARATOR + postId;
    }
}
