package com.team6.woorisai

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var navController: NavController
    private lateinit var appBarConfiguration: AppBarConfiguration

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        // 1. 상단 툴바(액션바) 설정 (activity_main.xml의 toolbar ID)
        // (상단바를 없애기로 했다면 이 부분은 주석 처리하거나 삭제해도 되지만,
        //  뒤로가기 버튼 기능을 위해 코드는 유지하고 XML에서 툴바를 숨기는 것이 안전합니다.
        //  하지만 현재 XML에는 toolbar가 없으므로 이 코드는 삭제합니다.)
        // setSupportActionBar(findViewById(R.id.toolbar)) <-- 삭제됨

        auth = FirebaseAuth.getInstance()

        // 2. 네비게이션 컨트롤러 설정
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        val navView: BottomNavigationView = findViewById(R.id.bottom_nav_view)

        // 3. 앱바 구성 (최상위 화면 지정 - 뒤로가기 버튼 안 나옴)
        val topLevelDestinations = setOf(
            R.id.navigation_compatibility,
            R.id.navigation_friends,
            R.id.navigation_leaderboard
        )
        appBarConfiguration = AppBarConfiguration(topLevelDestinations)

        // (참고: 상단 액션바가 없으므로 setupActionBarWithNavController는 호출하지 않습니다)

        // 🔴 [기능 1] 화면 이동 시 하단 탭 보이기/숨기기
        navController.addOnDestinationChangedListener { _, destination, _ ->
            if (destination.id in topLevelDestinations) {
                // 1. 탭 보이기
                navView.visibility = View.VISIBLE

                // 2. [핵심] 현재 화면(destination)에 맞는 탭 아이콘을 강제로 체크(선택)함
                // 이걸 해줘야 홈 버튼을 눌렀을 때 탭도 같이 '궁합'으로 바뀝니다.
                navView.menu.findItem(destination.id)?.isChecked = true
            } else {
                // 탭 숨기기
                navView.visibility = View.GONE
            }
        }

        // 🔴 [기능 2] 하단 탭 클릭 시 애니메이션 + 화면 이동
        navView.setOnItemSelectedListener { item ->
            // 1. 기본 네비게이션 동작 수행
            val handled = NavigationUI.onNavDestinationSelected(item, navController)

            if (handled) {
                // 2. 선택된 아이콘 뷰 찾기
                val view = navView.findViewById<View>(item.itemId)

                // 3. 통통 튀는 애니메이션 (1.0 -> 1.2 -> 1.0)
                view.animate()
                    .scaleX(1.2f)
                    .scaleY(1.2f)
                    .setDuration(100)
                    .withEndAction {
                        view.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(100)
                            .start()
                    }
                    .start()
            }
            handled
        }

        // 초기 선택 상태 동기화 (애니메이션 리스너 때문에 setupWithNavController 대신 직접 처리)
        navView.selectedItemId = R.id.navigation_compatibility
    }

    // 상단바가 없으므로 onSupportNavigateUp 등은 필요 없지만,
    // 만약 추후 툴바를 다시 살릴 경우를 위해 남겨둘 수 있습니다.
    // 현재는 물리 뒤로가기 키나 화면 내 홈 버튼을 사용하므로 삭제해도 무방합니다.
}