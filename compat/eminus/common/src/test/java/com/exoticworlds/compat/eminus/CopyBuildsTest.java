package com.exoticworlds.compat.eminus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class CopyBuildsTest {
    private static final long STORED = 7L;
    private static final long OTHER_STORED = 8L;
    private static final long FAR = 9_000L;
    private static final long NEAR = 1_000L;
    private static final long LONG_WAITING = 500L;

    private final CopyBuilds<String> copies = new CopyBuilds<>();

    @Test
    void aSecondCopyBeforeTheTaskIsTakenJoinsItAndIsDeliveredWithIt() {
        assertEquals(CopyBuilds.Offer.QUEUE, copies.offer(STORED, member(100L, 1L, NEAR)));
        assertEquals(CopyBuilds.Offer.JOINED, copies.offer(STORED, member(612L, 2L, FAR)));

        copies.taken(1L);
        assertEquals(List.of(612L), keys(copies.takeDelivered(1L)));
        assertTrue(copies.takeDelivered(1L).isEmpty(), "a group is delivered once");
    }

    @Test
    void aCopyAfterTheTaskIsTakenQueuesATaskOfItsOwn() {
        copies.offer(STORED, member(100L, 1L, NEAR));
        copies.taken(1L);

        assertEquals(CopyBuilds.Offer.QUEUE, copies.offer(STORED, member(612L, 2L, FAR)));
        assertTrue(copies.takeDelivered(1L).isEmpty(), "the copy asked after the build read its cell never rides it");
        assertTrue(copies.takeDelivered(2L).isEmpty());
    }

    @Test
    void aNearerCopyTakesTheLeadAndTheFartherTaskIsSkipped() {
        copies.offer(STORED, member(612L, 1L, FAR));
        assertEquals(CopyBuilds.Offer.QUEUE, copies.offer(STORED, member(100L, 2L, NEAR)));

        assertTrue(copies.trySkip(1L), "the farther task waits behind no one");
        assertFalse(copies.trySkip(2L));
        copies.taken(2L);
        assertEquals(List.of(612L), keys(copies.takeDelivered(2L)));
    }

    @Test
    void copiesOfAnotherStoredCellNeverJoin() {
        copies.offer(STORED, member(100L, 1L, NEAR));

        assertEquals(CopyBuilds.Offer.QUEUE, copies.offer(OTHER_STORED, member(200L, 2L, FAR)));
    }

    @Test
    void aFailedGroupHandsItsFollowersBackOnce() {
        copies.offer(STORED, member(100L, 1L, NEAR));
        copies.offer(STORED, member(612L, 2L, FAR));

        assertEquals(List.of(612L), keys(copies.takeDelivered(1L)));
        assertEquals(CopyBuilds.Offer.QUEUE, copies.offer(STORED, member(612L, 3L, FAR)));
    }

    @Test
    void aFillTakesTheLeadFromANearerRebuild() {
        copies.offer(STORED, member(100L, 1L, NEAR));
        assertEquals(CopyBuilds.Offer.QUEUE, copies.offer(STORED, fill(612L, 2L, FAR)));

        assertTrue(copies.trySkip(1L), "the rebuild waits behind no one once a fill leads its group");
        copies.taken(2L);
        assertEquals(List.of(100L), keys(copies.takeDelivered(2L)));
    }

    @Test
    void aNearerRebuildJoinsAGroupAFillLeads() {
        copies.offer(STORED, fill(612L, 1L, FAR));

        assertEquals(CopyBuilds.Offer.JOINED, copies.offer(STORED, member(100L, 2L, NEAR)));
        assertFalse(copies.trySkip(1L), "the fill keeps its place in the queue");
    }

    @Test
    void aNearerFillTakesTheLeadFromAFill() {
        copies.offer(STORED, fill(612L, 1L, FAR));

        assertEquals(CopyBuilds.Offer.QUEUE, copies.offer(STORED, fill(100L, 2L, NEAR)));
        assertTrue(copies.trySkip(1L));
    }

    @Test
    void aFartherCopyThatWaitedLongerTakesTheLead() {
        copies.offer(STORED, member(100L, 1L, NEAR));

        assertEquals(CopyBuilds.Offer.QUEUE, copies.offer(STORED, member(612L, 2L, LONG_WAITING)));
        assertTrue(copies.trySkip(1L));
    }

    @Test
    void aCopyOnScreenLeadsOneBehindTheCameraAndOneTheGameDraws() {
        copies.offer(STORED, placed(1L, new CopyBuilds.Place(false, false, true, NEAR)));
        assertEquals(CopyBuilds.Offer.QUEUE,
                copies.offer(STORED, placed(2L, new CopyBuilds.Place(true, true, true, FAR))));
        assertEquals(CopyBuilds.Offer.QUEUE,
                copies.offer(STORED, placed(3L, new CopyBuilds.Place(true, false, false, FAR))));
    }

    @Test
    void leadingAFollowerLeadsTheTaskThatBuildsIt() {
        copies.offer(STORED, member(100L, 1L, NEAR));
        copies.offer(STORED, member(612L, 2L, FAR));

        assertEquals(new CopyBuilds.Lead(100L, 1L), copies.lead(612L, 2L));
        copies.taken(1L);
        assertEquals(new CopyBuilds.Lead(100L, 1L), copies.lead(612L, 2L), "a retried task keeps its request");
        copies.takeDelivered(1L);
        assertEquals(new CopyBuilds.Lead(612L, 2L), copies.lead(612L, 2L));
    }

    @Test
    void aLedGroupKeepsItsLeaderUntilTheLeadMovesOn() {
        copies.offer(STORED, member(612L, 1L, FAR));
        copies.lead(612L, 1L);
        assertEquals(CopyBuilds.Offer.JOINED, copies.offer(STORED, fill(100L, 2L, NEAR)));

        copies.lead(200L, 9L);
        assertEquals(CopyBuilds.Offer.QUEUE, copies.offer(STORED, fill(100L, 3L, NEAR)));
    }

    private static CopyBuilds.Member<String> placed(long request, CopyBuilds.Place place) {
        return new CopyBuilds.Member<>(request, request, place, null, 0);
    }

    private static CopyBuilds.Member<String> member(long key, long request, long deadlineNanos) {
        return new CopyBuilds.Member<>(key, request, new CopyBuilds.Place(true, false, false, deadlineNanos), null, 0);
    }

    private static CopyBuilds.Member<String> fill(long key, long request, long deadlineNanos) {
        return new CopyBuilds.Member<>(key, request, new CopyBuilds.Place(true, false, true, deadlineNanos), null, 0);
    }

    private static List<Long> keys(List<CopyBuilds.Member<String>> members) {
        return members.stream().map(CopyBuilds.Member::key).toList();
    }
}
