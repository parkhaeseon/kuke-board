package kuke.board.comment.entity;

import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CommentPath {
    private String path;

    private static final String CHARSET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    // 1 depth당 5글자
    private static final int DEPTH_CHUNK_SIZE = 5;
    private static final int MAX_DEPTH = 5;

    // MIN_CHUNK = "00000", MAX_CHUNK = "zzzzz"
    private static final String MIN_CHUNK = String.valueOf(CHARSET.charAt(0)).repeat(DEPTH_CHUNK_SIZE);
    private static final String MAX_CHUNK = String.valueOf(CHARSET.charAt(CHARSET.length() - 1)).repeat(DEPTH_CHUNK_SIZE);

    public static CommentPath create(String path) {
        if(isDepthOverflowed(path)) {
            throw new IllegalStateException("Depth overflow");
        }

        CommentPath commentPath = new CommentPath();
        commentPath.path = path;
        return commentPath;
    }

    private static boolean isDepthOverflowed(String path) {
        return calDepth(path) > MAX_DEPTH;
    }

    private static int calDepth(String path) {
        // 25개의문자 / 5 = 5depth
        return path.length() / DEPTH_CHUNK_SIZE;
    }

    public int getDepth() {
        return calDepth(path);
    }

    public boolean isRoot() {
        return calDepth(path) == 1;
    }

    // 현재 path의 parentPath
    public String getParentPath() {
        /**
         * path = 00a0z 00002
         * path.length() = 10
         * DEPTH_CHUNK_SIZE = 5
         */
        return path.substring(0, path.length() - DEPTH_CHUNK_SIZE);
    }

    // 현재 path의 하위댓글의 path
    public CommentPath createChildCommentPath(String descendantsTopPath) {
        if(descendantsTopPath == null) {
            return CommentPath.create(path + MIN_CHUNK);
        }
        System.out.println("descendantsTopPath = " + descendantsTopPath);
        String chlidrenTopPath = findChlidrenTopPath(descendantsTopPath);
        System.out.println("chlidrenTopPath = " + chlidrenTopPath);
        CommentPath commentIncreasePath = CommentPath.create(increase(chlidrenTopPath));
        System.out.println("commentIncreasePath = " + commentIncreasePath);
        return commentIncreasePath;
    }

    private String findChlidrenTopPath(String descendantsTopPath) {
        /**
         * 00a0z에 대한 대댓글을 작성할 경우
         * DEPTH_CHUNK_SIZE = 5
         * descendantsTopPath = 00a0z 00002 00000
         * descendantsTopPath.length() = 15
         * getDepth() = 1
         */
        System.out.println("getDepth() = " + getDepth());

        return descendantsTopPath.substring(0, (getDepth() + 1) * DEPTH_CHUNK_SIZE);
        //return descendantsTopPath.substring(0, descendantsTopPath.length() - DEPTH_CHUNK_SIZE);
    }

    private String increase(String path) {
        String lastChunk = path.substring(path.length() - DEPTH_CHUNK_SIZE);
        System.out.println("path = " + path);
        System.out.println("lastChunk = " + lastChunk);
        if(isChunkOverflowed(lastChunk)) {
            throw new IllegalStateException("Chunk overflow");
        }

        int charsetLength = CHARSET.length();

        int value = 0;
        for(char ch : lastChunk.toCharArray()) {
            value = value * charsetLength + CHARSET.indexOf(ch);
        }

        value = value + 1;

        String result = "";
        for(int i=0; i < DEPTH_CHUNK_SIZE; i++) {
            result = CHARSET.charAt(value % charsetLength) + result;
            value /= charsetLength;
        }

        return path.substring(0, path.length() - DEPTH_CHUNK_SIZE) + result;
    }

    private boolean isChunkOverflowed(String lastChunk) {
        return MAX_CHUNK.equals(lastChunk);
    }
}
