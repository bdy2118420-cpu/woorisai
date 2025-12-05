package com.team6.woorisai

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment

// Activity나 Context에서 showCustomToast("메시지")로 바로 사용 가능
fun Context.showCustomToast(message: String) {
    // layout_custom_toast.xml을 가져옴
    val inflater = LayoutInflater.from(this)
    val layout = inflater.inflate(R.layout.layout_custom_toast, null)

    // 메시지 텍스트 설정
    val textView = layout.findViewById<TextView>(R.id.tv_toast_message)
    textView.text = message

    // 토스트 생성 및 설정
    with(Toast(applicationContext)) {
        setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, 150)
        duration = Toast.LENGTH_SHORT
        view = layout
        show()
    }
}

// Fragment에서도 showCustomToast("메시지")로 바로 사용 가능하도록 연결
fun Fragment.showCustomToast(message: String) {
    requireContext().showCustomToast(message)
}