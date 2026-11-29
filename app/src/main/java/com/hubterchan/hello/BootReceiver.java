package com.hubterchan.hello;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restarts the unlock watcher after the phone reboots, if it was switched on. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) && MainActivity.isEnabled(context)) {
            UnlockService.start(context);
        }
    }
}
