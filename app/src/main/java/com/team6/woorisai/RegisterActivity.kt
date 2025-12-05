package com.team6.woorisai

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.team6.woorisai.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // "회원가입 완료" 버튼 클릭
        binding.btnRegister.setOnClickListener {
            // 입력값 가져오기
            val email = binding.etEmailRegister.text.toString()
            val password = binding.etPasswordRegister.text.toString()
            val nickname = binding.etNicknameRegister.text.toString()
            val birthdate = binding.etBirthRegister.text.toString()

            // 🔴 [수정됨] 토글 버튼 그룹에서 선택된 ID로 성별 확인 (1: 남성, 0: 여성)
            val gender = if (binding.toggleGenderRegister.checkedButtonId == R.id.btn_gender_male) "1" else "0"

            // 유효성 검사
            if (email.isEmpty() || password.isEmpty() || nickname.isEmpty() || birthdate.isEmpty()) {
                Toast.makeText(this, "모든 항목을 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.length < 6) {
                Toast.makeText(this, "비밀번호는 6자리 이상이어야 합니다.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (birthdate.length != 8) {
                Toast.makeText(this, "생년월일은 8자리(YYYYMMDD)로 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Firebase로 신규 사용자 생성
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(this, "회원가입 성공!", Toast.LENGTH_SHORT).show()

                        val user = auth.currentUser
                        if (user != null) {
                            // Firestore DB에 사용자 정보 저장
                            saveUserToFirestore(user, email, nickname, birthdate, gender)
                        } else {
                            goToMainActivity()
                        }

                    } else {
                        Toast.makeText(this, "회원가입 실패: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }

    // 사용자를 Firestore에 저장하는 함수
    private fun saveUserToFirestore(
        user: FirebaseUser,
        email: String,
        nickname: String,
        birthdate: String,
        gender: String
    ) {
        // DB에 저장할 데이터 구조
        val userMap = hashMapOf(
            "uid" to user.uid,
            "email" to email,
            "nickname" to nickname,
            "birthdate" to birthdate,
            "gender" to gender,
            "friends" to emptyList<String>()
        )

        // 'users' 컬렉션에 저장
        db.collection("users").document(user.uid)
            .set(userMap)
            .addOnSuccessListener {
                goToMainActivity()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "DB 저장 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun goToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}