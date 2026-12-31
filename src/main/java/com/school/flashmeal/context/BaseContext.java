package com.school.flashmeal.context;

public class BaseContext {
    public static final ThreadLocal<Integer> currentUserId= new ThreadLocal<>();

    public static final ThreadLocal<Long> currentUserLongId= new ThreadLocal<>();

    public static void setCurrentUserId(int userId) {
        currentUserId.set(userId);
    }

    public static void setCurrentUserLongId(long userId) {
        currentUserLongId.set(userId);
    }

    public static Integer getCurrentUserId() {
        return currentUserId.get();
    }

    public static Long getCurrentUserLongId() {
        return currentUserLongId.get();
    }

    public static void removeCurrentUserId() {
        currentUserId.remove();
    }

    public static void removeCurrentUserLongId() {
        currentUserLongId.remove();
    }
}
