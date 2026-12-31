package com.exoticworlds.compat.eminus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

public final class CopyBuilds<H> {
    private static final long NOTHING_LED = 0L;

    public enum Offer {
        QUEUE, JOINED
    }

    public record Place(boolean isInView, boolean isDrawnByGame, boolean isFirstMesh, long deadlineNanos)
            implements Comparable<Place> {
        private static final Comparator<Place> QUEUE_ORDER = Comparator.comparing((Place place) -> !place.isInView)
                .thenComparing(Place::isDrawnByGame)
                .thenComparing(place -> !place.isFirstMesh)
                .thenComparingLong(Place::deadlineNanos);

        @Override
        public int compareTo(Place other) {
            return QUEUE_ORDER.compare(this, other);
        }
    }

    public record Member<H>(long key, long request, Place place, @Nullable H held, int references) {
    }

    public record Lead(long key, long request) {
    }

    private static final class Group<H> {
        private final long storedKey;
        private final List<Member<H>> followers = new ArrayList<>();
        private Member<H> leader;

        private Group(long storedKey, Member<H> leader) {
            this.storedKey = storedKey;
            this.leader = leader;
        }
    }

    private final Map<Long, Group<H>> waiting = new HashMap<>();
    private final Map<Long, Group<H>> byRequest = new HashMap<>();
    private final Set<Long> absorbed = new HashSet<>();

    private long ledRequest = NOTHING_LED;

    public synchronized Offer offer(long storedKey, Member<H> member) {
        Group<H> group = this.waiting.get(storedKey);
        if (group == null) {
            group = new Group<>(storedKey, member);
            this.waiting.put(storedKey, group);
            this.byRequest.put(member.request(), group);
            return Offer.QUEUE;
        }

        this.byRequest.put(member.request(), group);
        Member<H> leader = group.leader;
        if (leader.request() == this.ledRequest || member.place().compareTo(leader.place()) >= 0) {
            group.followers.add(member);
            return Offer.JOINED;
        }

        this.absorbed.add(leader.request());
        group.followers.add(leader);
        group.leader = member;
        return Offer.QUEUE;
    }

    public synchronized Lead lead(long key, long request) {
        Group<H> group = this.byRequest.get(request);
        Lead lead = group == null ? new Lead(key, request) : new Lead(group.leader.key(), group.leader.request());
        this.ledRequest = lead.request();
        return lead;
    }

    public synchronized boolean trySkip(long request) {
        return this.absorbed.remove(request);
    }

    public synchronized void taken(long request) {
        Group<H> group = this.byRequest.get(request);
        if (group != null) {
            this.waiting.remove(group.storedKey, group);
        }
    }

    public synchronized List<Member<H>> takeDelivered(long request) {
        Group<H> group = this.byRequest.remove(request);
        if (group == null) {
            return List.of();
        }

        this.waiting.remove(group.storedKey, group);
        for (Member<H> follower : group.followers) {
            this.byRequest.remove(follower.request(), group);
        }

        return List.copyOf(group.followers);
    }

    public synchronized void clear() {
        this.waiting.clear();
        this.byRequest.clear();
        this.absorbed.clear();
        this.ledRequest = NOTHING_LED;
    }
}
