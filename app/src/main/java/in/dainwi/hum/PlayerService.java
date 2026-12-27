package in.dainwi.hum;

import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.IBinder;

/** Keeps the music playing when the screen is off or another app is open. The player does the work. */
public final class PlayerService extends Service {
    @Override public int onStartCommand(Intent intent, int flags, int id) {
        Player player = Player.get(this);
        String action = intent == null ? null : intent.getAction();
        if (action != null) {
            player.command(action);
        } else {
            // Android ends the app if this is late, so it comes before anything that takes time.
            startForeground(Player.NOTE, player.note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            player.serviceStarted(this);
        }
        return START_NOT_STICKY;
    }

    @Override public void onTaskRemoved(Intent root) {
        Player.get(this).appSwipedAway();
    }

    @Override public void onDestroy() {
        Player.get(this).serviceEnded(this);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }
}
