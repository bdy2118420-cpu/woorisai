package com.team6.woorisai

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 이 Activity는 UI가 없으므로 setContentView()를 호출하지 않습니다.

        auth = FirebaseAuth.getInstance()

        // 1초 딜레이 후 실행
        Handler(Looper.getMainLooper()).postDelayed({
            // 현재 로그인된 사용자가 있는지 확인
            if (auth.currentUser == null) {
                // 로그인 X -> LoginActivity로 이동
                startActivity(Intent(this, LoginActivity::class.java))
            } else {
                // 로그인 O -> MainActivity로 이동
                startActivity(Intent(this, MainActivity::class.java))
            }
            // SplashActivity 종료
            finish()
        }, 1000) // 1초 (1000ms)
    }
}