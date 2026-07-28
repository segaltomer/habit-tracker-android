package com.tomersegal.habittracker.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

public class NetworkReceiver extends BroadcastReceiver {

    public interface NetworkListener {
        void onNetworkRestored();
        void onNetworkLost();
    }

    private static NetworkListener listener;

    public static void setNetworkListener(NetworkListener l) {
        listener = l;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        ConnectivityManager cm =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
        boolean isConnected = activeNetwork != null && activeNetwork.isConnectedOrConnecting();

        if (isConnected) {
            if (listener != null) listener.onNetworkRestored();
        } else {
            if (listener != null) listener.onNetworkLost();
        }
    }
}