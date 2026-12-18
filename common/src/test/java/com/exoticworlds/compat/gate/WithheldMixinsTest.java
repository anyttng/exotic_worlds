package com.exoticworlds.compat.gate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WithheldMixinsTest {
    private static final String MIXIN = "com.exoticworlds.mixin.FixtureMixin";
    private static final String FIXTURE = WithheldMixinsTest.class.getName();
    private static final String HOLDING = FIXTURE + "#isHolding";
    private static final String STANDING_DOWN = FIXTURE + "#isStandingDown";
    private static final String INSTANCE_BOUND = FIXTURE + "#isInstanceBound";
    private static final String COUNTING = FIXTURE + "#countMixins";
    private static final String ABSENT_CLASS = "com.exoticworlds.compat.NoSuchMod#isInstalled";
    private static final String ABSENT_METHOD = FIXTURE + "#isNowhere";
    private static final String NO_METHOD = FIXTURE;

    @TempDir
    Path resources;

    public static boolean isHolding() {
        return true;
    }

    public static boolean isStandingDown() {
        return false;
    }

    public boolean isInstanceBound() {
        return true;
    }

    public static int countMixins() {
        return 1;
    }

    @Test
    void aMixinNoCompatDeclaresIsApplied() throws IOException {
        assertFalse(WithheldMixins.isWithheld(loader(), MIXIN), "no resource on the class path names the mixin");
    }

    @Test
    void aMixinWhoseConditionHoldsIsWithheld() throws IOException {
        declare(HOLDING);

        assertTrue(WithheldMixins.isWithheld(loader(), MIXIN), "the declared condition answers true");
    }

    @Test
    void aMixinWhoseConditionDoesNotHoldIsApplied() throws IOException {
        declare(STANDING_DOWN);

        assertFalse(WithheldMixins.isWithheld(loader(), MIXIN), "the declared condition answers false");
    }

    @Test
    void aDeclarationNamingAnAbsentClassIsRefused() throws IOException {
        declare(ABSENT_CLASS);

        assertThrows(IllegalStateException.class, () -> WithheldMixins.isWithheld(loader(), MIXIN),
                "a declaration whose class is gone must stop the start, never apply the mixin silently");
    }

    @Test
    void aDeclarationNamingAnAbsentMethodIsRefused() throws IOException {
        declare(ABSENT_METHOD);

        assertThrows(IllegalStateException.class, () -> WithheldMixins.isWithheld(loader(), MIXIN),
                "a declaration whose method was renamed must stop the start");
    }

    @Test
    void aDeclarationNamingAnInstanceMethodIsRefused() throws IOException {
        declare(INSTANCE_BOUND);

        assertThrows(IllegalStateException.class, () -> WithheldMixins.isWithheld(loader(), MIXIN),
                "a condition is called with no instance");
    }

    @Test
    void aDeclarationNamingAMethodThatIsNotBooleanIsRefused() throws IOException {
        declare(COUNTING);

        assertThrows(IllegalStateException.class, () -> WithheldMixins.isWithheld(loader(), MIXIN),
                "a condition answers yes or no");
    }

    @Test
    void aDeclarationWithoutAMethodIsRefused() throws IOException {
        declare(NO_METHOD);

        assertThrows(IllegalStateException.class, () -> WithheldMixins.isWithheld(loader(), MIXIN),
                "a declaration is <class>#<method>");
    }

    private void declare(String reference) throws IOException {
        Files.writeString(this.resources.resolve(WithheldMixins.RESOURCE_PREFIX + MIXIN), reference + "\n");
    }

    private ClassLoader loader() throws IOException {
        return new URLClassLoader(new URL[] {this.resources.toUri().toURL()},
                WithheldMixinsTest.class.getClassLoader());
    }
}
