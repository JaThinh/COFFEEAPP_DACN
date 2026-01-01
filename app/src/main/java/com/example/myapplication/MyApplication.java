package com.example.myapplication;

import android.app.Application;

import com.cloudinary.android.MediaManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory;

import java.util.HashMap;
import java.util.Map;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this); 
        
        FirebaseAppCheck firebaseAppCheck = FirebaseAppCheck.getInstance();
        
        if (BuildConfig.DEBUG) {
            firebaseAppCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
            );
        } else {
            firebaseAppCheck.installAppCheckProviderFactory(
                    PlayIntegrityAppCheckProviderFactory.getInstance()
            );
        }

        // Khởi tạo Cloudinary với tài khoản mới của bạn
        initCloudinary();
    }

    private void initCloudinary() {
        Map config = new HashMap();
        config.put("cloud_name", "dqdexwjxg"); 
        config.put("api_key", "761699674515174");
        config.put("api_secret", "cWGawsYOh-O9E6TuxGIgmFyPP08");
        // Android SDK sử dụng MediaManager để tối ưu hóa việc upload và quản lý ảnh trên Mobile
        MediaManager.init(this, config);
    }
}
