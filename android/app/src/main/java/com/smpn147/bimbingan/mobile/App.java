package com.smpn147.bimbingan.mobile;

import android.app.Application;
import com.smpn147.bimbingan.mobile.db.Db;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Db.init();
    }
}
