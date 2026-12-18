package de.dennisguse.opentracks.p0.gps;

import android.view.View;
import android.widget.*;
import androidx.activity.result.contract.ActivityResultContracts;
import de.dennisguse.opentracks.AbstractActivity;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.p0.data.SessionStore;
import de.dennisguse.opentracks.services.TrackRecordingService;
import java.nio.charset.StandardCharsets;

public final class GnssActivity extends AbstractActivity {
    private TextView report;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            var active = TrackRecordingService.activeTrackId(GnssActivity.this);
            var journal = new SessionStore(GnssActivity.this).recover();
            report.setText(GpsDiagnostics.report() + "\nSession=" + (active != null ? "active" : journal.phase().name()));
            report.postDelayed(this, 1000);
        }
    };
    private final androidx.activity.result.ActivityResultLauncher<String> save =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/plain"), uri -> {
                if (uri == null) return;
                String text = report.getText().toString();
                new Thread(() -> {
                    try (var out = getContentResolver().openOutputStream(uri, "wt")) {
                        if (out == null) throw new java.io.IOException();
                        out.write(text.getBytes(StandardCharsets.UTF_8));
                    } catch (Exception e) {
                        runOnUiThread(() -> Toast.makeText(this, R.string.p0_export_failed, Toast.LENGTH_LONG).show());
                    }
                }, "gnss-report").start();
            });
    @Override protected View createRootView() {
        var scroll = new ScrollView(this);
        var panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(32,32,32,32);
        report = new TextView(this);
        report.setTextIsSelectable(true);
        panel.addView(report);
        var button = new Button(this);
        button.setText(R.string.p093_report);
        button.setOnClickListener(v -> save.launch("GNSS.txt"));
        panel.addView(button);
        scroll.addView(panel);
        return scroll;
    }
    @Override protected void onStart() { super.onStart(); tick.run(); }
    @Override protected void onStop() { report.removeCallbacks(tick); super.onStop(); }
}
