package com.bah.app;

import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.provider.Settings;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * Petit pont vers le Wi-Fi.
 *
 * Depuis Android 10 (API 29), une application ordinaire ne peut plus activer ni
 * désactiver le Wi-Fi : Google a retiré ce droit. Ce plugin se contente donc
 * d'ouvrir le panneau système, où le parent bascule l'interrupteur en un geste,
 * et de lire l'état courant pour l'afficher.
 */
@CapacitorPlugin(name = "WifiPanel")
public class WifiPanelPlugin extends Plugin {

    @PluginMethod
    public void etat(PluginCall call) {
        JSObject ret = new JSObject();
        try {
            WifiManager wifi = (WifiManager) getContext()
                    .getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            ret.put("actif", wifi != null && wifi.isWifiEnabled());
            if (wifi != null) {
                ret.put("connecte", wifi.getConnectionInfo() != null
                        && wifi.getConnectionInfo().getNetworkId() != -1);
            } else {
                ret.put("connecte", false);
            }
        } catch (Exception e) {
            ret.put("actif", false);
            ret.put("connecte", false);
            ret.put("erreur", String.valueOf(e.getMessage()));
        }
        call.resolve(ret);
    }

    @PluginMethod
    public void ouvrir(PluginCall call) {
        try {
            Intent intent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Panneau compact : un seul interrupteur, sans quitter l'application.
                intent = new Intent(Settings.Panel.ACTION_WIFI);
            } else {
                intent = new Intent(Settings.ACTION_WIFI_SETTINGS);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            call.resolve();
        } catch (Exception e) {
            try {
                Intent secours = new Intent(Settings.ACTION_WIFI_SETTINGS);
                secours.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(secours);
                call.resolve();
            } catch (Exception e2) {
                call.reject("Impossible d'ouvrir les réglages Wi-Fi : " + e2.getMessage());
            }
        }
    }
}
