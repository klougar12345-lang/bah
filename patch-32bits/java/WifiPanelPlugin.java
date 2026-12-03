package com.bah.app;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.provider.Settings;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * Pont vers les réglages système.
 *
 * Deux contraintes se croisent ici :
 *
 * 1. Depuis Android 10, une application ordinaire ne peut plus activer le Wi-Fi
 *    (Google a retiré ce droit) : on ouvre le panneau système, le parent touche.
 *
 * 2. L'application tourne en mode « epingle » (lock task) pour empecher le volet
 *    de notifications et les autres applications de s'ouvrir. Dans ce mode, lancer
 *    une autre activite est refuse : on se desepingle le temps du reglage, puis
 *    on se reepingle au retour.
 */
@CapacitorPlugin(name = "WifiPanel")
public class WifiPanelPlugin extends Plugin {

    private boolean reprendreEpinglage = false;

    @PluginMethod
    public void etat(PluginCall call) {
        JSObject ret = new JSObject();
        try {
            WifiManager wifi = (WifiManager) getContext()
                    .getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            ret.put("actif", wifi != null && wifi.isWifiEnabled());
            if (wifi != null && wifi.getConnectionInfo() != null) {
                ret.put("connecte", wifi.getConnectionInfo().getNetworkId() != -1);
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

    /** Niveau de batterie, pour l'afficher dans l'interface. */
    @PluginMethod
    public void niveau(PluginCall call) {
        JSObject ret = new JSObject();
        try {
            IntentFilter filtre = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Intent etat = getContext().registerReceiver(null, filtre);
            int brut = etat != null ? etat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) : -1;
            int echelle = etat != null ? etat.getIntExtra(BatteryManager.EXTRA_SCALE, -1) : -1;
            int pourcentage = (brut >= 0 && echelle > 0)
                    ? Math.round(brut * 100f / echelle) : -1;
            int statut = etat != null
                    ? etat.getIntExtra(BatteryManager.EXTRA_STATUS, -1) : -1;
            ret.put("niveau", pourcentage);
            ret.put("charge", statut == BatteryManager.BATTERY_STATUS_CHARGING
                    || statut == BatteryManager.BATTERY_STATUS_FULL);
        } catch (Exception e) {
            ret.put("niveau", -1);
            ret.put("charge", false);
        }
        call.resolve(ret);
    }

    /** Ouvre le panneau Wi-Fi du systeme, en se desepinglant le temps necessaire. */
    @PluginMethod
    public void ouvrir(PluginCall call) {
        lancer(Settings.Panel.ACTION_WIFI);
        call.resolve();
    }

    /** Ouvre les reglages Android complets. */
    @PluginMethod
    public void ouvrirReglages(PluginCall call) {
        lancer(Settings.ACTION_SETTINGS);
        call.resolve();
    }

    private void lancer(String action) {
        Activity activite = getActivity();
        ActivityManager gestion = (ActivityManager) getContext()
                .getSystemService(Context.ACTIVITY_SERVICE);
        boolean epingle = gestion != null
                && gestion.getLockTaskModeState() != ActivityManager.LOCK_TASK_MODE_NONE;
        if (activite != null && epingle) {
            try {
                activite.stopLockTask();
                reprendreEpinglage = true;
            } catch (Exception e) {
                reprendreEpinglage = false;
            }
        }
        try {
            Intent intention = new Intent(action);
            intention.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intention);
        } catch (Exception e) {
            try {
                Intent secours = new Intent(Settings.ACTION_SETTINGS);
                secours.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(secours);
            } catch (Exception e2) {
                // rien d'autre a tenter
            }
        }
    }

    @Override
    protected void handleOnResume() {
        super.handleOnResume();
        if (reprendreEpinglage) {
            reprendreEpinglage = false;
            Activity activite = getActivity();
            if (activite != null) {
                try {
                    activite.startLockTask();
                } catch (Exception e) {
                    // l'epinglage sera retabli au prochain lancement
                }
            }
        }
    }
}
