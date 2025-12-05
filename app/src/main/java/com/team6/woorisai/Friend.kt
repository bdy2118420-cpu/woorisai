package com.team6.woorisai

// Firestore에서 가져온 친구 정보를 담을 데이터 클래스
data class Friend(
    val uid: String = "",
    val email: String = "",
    val nickname: String = "",
    // 🔴 [추가] 이 필드들이 있어야 친구 정보를 불러올 수 있습니다.
    val birthdate: String = "",
    val gender: String = "" // 1: 남성, 0: 여성
)