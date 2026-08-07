package com.starrycamping.app

import android.app.Application
import android.content.pm.PackageManager
import android.util.Base64
import android.util.Log
import com.kakao.vectormap.KakaoMapSdk
import org.osmdroid.config.Configuration
import java.security.MessageDigest

class StarCampingApplication : Application() {

    companion object {
        var isSdkInitialized = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().userAgentValue = packageName
        logKeyHash()
        try {
            KakaoMapSdk.init(this, "0d045ab2b6c81e91a700cd70a46b4587")
            isSdkInitialized = true
            Log.d("KakaoMapSdk", "SDK init 성공")
        } catch (t: Throwable) {
            Log.e("KakaoMapSdk", "SDK init 실패: ${t::class.java.name}: ${t.message}", t)
        }
    }

    private fun logKeyHash() {
        try {
            @Suppress("DEPRECATION")
            val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            for (signature in info.signatures ?: emptyArray()) {
                val md = MessageDigest.getInstance("SHA")
                md.update(signature.toByteArray())
                val hash = Base64.encodeToString(md.digest(), Base64.DEFAULT).trim()
                Log.d("KeyHash", ">>> 키 해시: $hash <<<")
            }
        } catch (e: Exception) {
            Log.e("KeyHash", "키 해시 추출 실패: ${e.message}")
        }
    }
}
