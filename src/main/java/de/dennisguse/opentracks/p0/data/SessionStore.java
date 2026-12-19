package de.dennisguse.opentracks.p0.data;

import android.content.Context;
import android.content.SharedPreferences;
import de.dennisguse.opentracks.p0.recording.RecordingSession;

/** Small session-intent journal. Workout/sensor data remains in the original SQLite database. */
public final class SessionStore {
    private final SharedPreferences preferences;
    public SessionStore(Context context) { preferences=context.getSharedPreferences("p0_session",Context.MODE_PRIVATE); }
    public RecordingSession recover() {
        // A stopped process cannot prove it is recording; service status is authoritative after binding.
        long id = preferences.getLong("track", -1);
        // Only a successful final flush writes this receipt. An absent service proves nothing.
        if (id > 0 && id == preferences.getLong("finished", -1)) return RecordingSession.ready();
        return RecordingSession.recover(id,false);
    }
    public void save(RecordingSession session) {
        SharedPreferences.Editor editor=preferences.edit();
        switch (session.phase()) {
            case RECORDING, PAUSED, FINISHING -> {
                editor.putLong("track",session.trackId());
                if (preferences.getLong("finished", -1) == session.trackId()) editor.remove("finished");
            }
            case FINISHED -> {
                long pending = preferences.getLong("track", -1);
                if (pending > 0 && pending != session.trackId()) throw new IllegalStateException("Stale finish");
                editor.remove("track").putLong("finished",session.trackId());
            }
            default -> editor.remove("track");
        }
        if(!editor.commit())throw new IllegalStateException("Could not save session intent");
    }
}
