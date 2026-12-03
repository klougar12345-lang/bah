package com.bah.app;

import android.os.Bundle;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        // Déclaré avant super.onCreate : Capacitor n'enregistre plus les plugins
        // une fois la WebView chargée.
        registerPlugin(WifiPanelPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
