package com.google.codelab.mlkit;

import android.app.Application;
import android.location.Location;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class MyApplication extends Application {

    private static MyApplication singleton;
    private List<Location> savedLocations;

    public static final String TAG = MyApplication.class.getSimpleName();
    public NetworkMonitoringUtil mNetworkMonitoringUtil;

    public List<Location> getSavedLocations() {
        return savedLocations;
    }

    public void setLocationList(List<Location> savedLocations) {
        this.savedLocations = savedLocations;
    }

    public MyApplication getInstance() {
        return singleton;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        Log.d(TAG, "onCreate() called");
        mNetworkMonitoringUtil = new NetworkMonitoringUtil(getApplicationContext());
        mNetworkMonitoringUtil.checkNetworkState();
        mNetworkMonitoringUtil.registerNetworkCallbackEvents();

        singleton = this;
        savedLocations = new ArrayList<>();
    }
}
