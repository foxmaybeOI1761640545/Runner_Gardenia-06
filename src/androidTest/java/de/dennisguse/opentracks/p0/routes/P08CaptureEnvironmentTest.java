package de.dennisguse.opentracks.p0.routes;

import android.provider.Settings;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** Device-only evidence safeguard. Does not alter any original UI test or production setting. */
public final class P08CaptureEnvironmentTest {
    @Test public void actualManagedDeviceDisablesWindowTransitionsBeforeNativeEvidence() throws Exception {
        android.content.Context context = ApplicationProvider.getApplicationContext();
        org.json.JSONObject scales = new org.json.JSONObject();
        for (String key : new String[]{Settings.Global.WINDOW_ANIMATION_SCALE,
                Settings.Global.TRANSITION_ANIMATION_SCALE, Settings.Global.ANIMATOR_DURATION_SCALE}) {
            float value = Settings.Global.getFloat(context.getContentResolver(), key, -1f);
            assertEquals("Native evidence requires disabled test-device transitions: " + key, 0f, value, 0f);
            scales.put(key, value);
        }
        String path = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");
        File root = path == null ? new File(context.getExternalMediaDirs()[0], "additional_test_output") : new File(path);
        File directory = new File(root, "p08-capture");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        org.json.JSONObject proof = new org.json.JSONObject().put("source", InstrumentationRegistry.getArguments().getString("buildCommit"))
                .put("api", android.os.Build.VERSION.SDK_INT).put("scales", scales).put("testDeviceOnly", true);
        try (FileOutputStream out = new FileOutputStream(new File(directory, "environment.json"))) {
            out.write(proof.toString(2).getBytes(StandardCharsets.UTF_8));
        }
    }
}
