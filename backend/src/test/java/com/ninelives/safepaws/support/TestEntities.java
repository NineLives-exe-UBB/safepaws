package com.ninelives.safepaws.support;

import com.ninelives.safepaws.model.User;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

/**
 * Entities as they come back from the database, for unit tests without one: JPA sets the id and
 * Hibernate the creation time, and neither has a setter.
 */
public final class TestEntities {

    private TestEntities() {
    }

    public static User user(Long id) {
        return user(id, "user" + id + "@safepaws.dev", "User " + id);
    }

    public static User user(Long id, String email, String displayName) {
        return withId(new User(email, "hash", displayName), id);
    }

    public static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    public static <T> T withCreatedAt(T entity, LocalDateTime createdAt) {
        ReflectionTestUtils.setField(entity, "createdAt", createdAt);
        return entity;
    }
}
