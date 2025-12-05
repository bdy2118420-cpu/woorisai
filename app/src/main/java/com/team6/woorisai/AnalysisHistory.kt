package com.team6.woorisai

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class AnalysisHistory(
    val requesterUid: String = "",
    val requesterNickname: String = "",
    val targetNickname: String = "",
    val finalScore: Float = 0f,
    val stressScore: Float = 0f,

    // 🔴 [추가됨] 상세 결과를 위해 필요한 데이터들
    val orgScore: Float = 0f,
    val sal0Keywords: List<String> = emptyList(),
    val sal1Keywords: List<String> = emptyList(),

    @ServerTimestamp
    val analyzedAt: Date? = null
)