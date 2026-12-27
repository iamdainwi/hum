package in.dainwi.hum;

import android.app.ActivityOptions;
import android.os.Build;
import android.os.Bundle;

/** The one place with calls that Android 12 doesn't have yet. */
final class Newer {
    /** Since Android 14 an app has to agree that something it asks for may open on the screen. Otherwise nothing appears, without an error. */
    static Bundle mayOpen() {
        if (Build.VERSION.SDK_INT < 34) return null;
        return ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle();
    }
}
