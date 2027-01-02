package com.exoticworlds.compat.eminus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import com.eminus.session.client.ClientSession;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LapClipTest {
    private static final String QUADS = """
            #version 330
            uniform sampler2D Atlas;
            void main() {
                fragColor = vec4(1.0);
            }
            """;
    private static final String PREFIXED_QUADS = """
            #version 330
            uniform sampler2D EminusAtlas;
            void main() {
                fragColor = vec4(1.0);
            }
            """;
    private static final String UNKNOWN_QUADS = """
            #version 330
            uniform sampler2D Albedo;
            void main() {
                fragColor = vec4(1.0);
            }
            """;
    private static final String PACK = """
            uniform sampler2D Atlas;
            EminusFragment eminus_fragment() {
                return f;
            }
            """;

    @Test
    void theLapDiscardsOnlyAfterTheWholeBody() {
        String rewritten = LapClip.rewrite("eminus", "core/far_quads", QUADS);
        int function = rewritten.indexOf("bool toroidal_outside_lap(");
        int body = rewritten.indexOf("fragColor = vec4(1.0);");
        int call = rewritten.indexOf("    toroidal_unclipped_main();");
        int discard = rewritten.indexOf("toroidal_outside_lap(cellOrigin, voxelPoint, variantInfo.w)");
        assertTrue(function >= 0 && function < body && body < call && call < discard, rewritten);
    }

    @Test
    void thePackFragmentDiscardsWithItsOwnInputs() {
        String rewritten = LapClip.rewrite("eminus", "core/far_pack", PACK);
        assertTrue(rewritten.contains("toroidal_outside_lap(eminus_cellOrigin, eminus_voxelPoint,"
                + " eminus_variantInfo.w)"), rewritten);
    }

    @Test
    void aPrefixedFrameIsReadByItsPrefixedCamera() {
        String rewritten = LapClip.rewrite("eminus", "core/far_quads", PREFIXED_QUADS);
        assertTrue(rewritten.contains("origin.xz - EminusCameraBlockPos.xz"), rewritten);
        assertTrue(rewritten.contains("+ EminusCameraOffset.xz"), rewritten);
    }

    @Test
    void thePublishedFrameIsReadByItsOwnCamera() {
        String rewritten = LapClip.rewrite("eminus", "core/far_quads", QUADS);
        assertTrue(rewritten.contains("origin.xz - CameraBlockPos.xz"), rewritten);
        assertTrue(rewritten.contains("+ CameraOffset.xz"), rewritten);
        assertFalse(rewritten.contains("EminusCamera"), rewritten);
    }

    @Test
    void aFrameOfNeitherNameIsLeftAlone() {
        assertEquals(UNKNOWN_QUADS, LapClip.rewrite("eminus", "core/far_quads", UNKNOWN_QUADS));
    }

    @Test
    void aBodyInAnIncludeIsCalledFromTheClippedEntryPoint() {
        String include = "#include <eminus:core/far_pack.fsh.glsl>";
        String rewritten = LapClip.rewrite("eminus", "core/far_pack", "uniform sampler2D EminusAtlas;\n" + include);
        List<String> lines = rewritten.lines().toList();
        int body = lines.indexOf(include);
        assertEquals("#define eminus_fragment toroidal_unclipped_eminus_fragment", lines.get(body - 1), rewritten);
        assertEquals("#undef eminus_fragment", lines.get(body + 1), rewritten);
        assertEquals("EminusFragment eminus_fragment() {", lines.get(body + 2), rewritten);
        assertEquals("    EminusFragment toroidal_kept = toroidal_unclipped_eminus_fragment();", lines.get(body + 3),
                rewritten);
        assertEquals("    return toroidal_kept;", lines.get(lines.size() - 2), rewritten);
        assertTrue(lines.indexOf("        discard;") > body + 3, rewritten);
    }

    @ParameterizedTest
    @ValueSource(strings = {"core/far_quads", "core/far_pack"})
    void theShadersOfTheEminusBuildTheSuiteCarriesTakeTheClip(String shader) throws IOException {
        String source;
        try (InputStream file = ClientSession.class.getResourceAsStream("/assets/eminus/shaders/" + shader + ".fsh")) {
            source = new String(Objects.requireNonNull(file, shader).readAllBytes(), StandardCharsets.UTF_8);
        }

        assertTrue(LapClip.rewrite("eminus", shader, source).contains("if (toroidal_outside_lap("), shader);
    }

    @Test
    void anyOtherShaderIsLeftAlone() {
        assertEquals(QUADS, LapClip.rewrite("eminus", "core/far_boxes", QUADS));
        assertEquals(QUADS, LapClip.rewrite("minecraft", "core/far_quads", QUADS));
        assertEquals(QUADS, LapClip.rewrite("eminus", null, QUADS));
        assertEquals("no entry point", LapClip.rewrite("eminus", "core/far_quads", "no entry point"));
    }

    @Test
    void onlyTheRewrittenFarShadersTakeTheLapDefines() {
        assertTrue(LapClip.isRewritten("eminus", "core/far_quads"));
        assertTrue(LapClip.isRewritten("eminus", "core/far_pack"));
        assertFalse(LapClip.isRewritten("eminus", "core/far_boxes"));
        assertFalse(LapClip.isRewritten("eminus", "core/far_beams"));
        assertFalse(LapClip.isRewritten("eminus", "core/far_pack_beams"));
        assertFalse(LapClip.isRewritten("minecraft", "core/far_quads"));
        assertFalse(LapClip.isRewritten("eminus", null));
    }

    @Test
    void onlyAFragmentFileNamesAShader() {
        assertEquals("core/far_quads", LapClip.fragmentShader("shaders/core/far_quads.fsh"));
        assertNull(LapClip.fragmentShader("shaders/core/far_quads.vsh"));
        assertNull(LapClip.fragmentShader("shaders/include/far_frame.glsl"));
    }
}
