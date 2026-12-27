package in.dainwi.hum;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;

/** Hears the Play button on earphones when the app isn't running, and carries on with the last song. */
public final class ButtonReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        KeyEvent key = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
        if (key == null || key.getAction() != KeyEvent.ACTION_DOWN) return;
        int code = key.getKeyCode();
        if (code == KeyEvent.KEYCODE_MEDIA_PLAY || code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_HEADSETHOOK) {
            Player.get(context).playLast();
        }
    }
}
