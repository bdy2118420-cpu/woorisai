package com.team6.woorisai

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.team6.woorisai.databinding.FragmentCompatibilityBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CompatibilityFragment : Fragment() {

    private var _binding: FragmentCompatibilityBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCompatibilityBinding.inflate(inflater, container, false)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 🔴 [신규 코드 추가] 클릭 시 쫀득한 반응 애니메이션 적용
        AnimationUtils.setBouncyClickEffect(binding.cardNormalMode)
        AnimationUtils.setBouncyClickEffect(binding.cardCelebMode)

        // 🔴 로그아웃 버튼에도 적용하면 좋습니다
        AnimationUtils.setBouncyClickEffect(binding.btnLogout)

        // 🔴 [추가] 사용자 닉네임 가져와서 환영 문구 설정
        loadUserNickname()

        // 🔴 [추가] 로그아웃 버튼 클릭 리스너
        binding.btnLogout.setOnClickListener {
            auth.signOut()
            Toast.makeText(context, "로그아웃 되었습니다.", Toast.LENGTH_SHORT).show()

            // LoginActivity로 이동 및 현재 Activity 종료
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        // 화면 이동 리스너 (기존 유지)
        binding.cardNormalMode.setOnClickListener {
            findNavController().navigate(R.id.action_comp_to_normal)
        }

        binding.cardCelebMode.setOnClickListener {
            findNavController().navigate(R.id.action_comp_to_celeb)
        }

    }

    private fun loadUserNickname() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val nickname = document.getString("nickname") ?: "사용자"
                        binding.tvWelcomeMessage.text = "${nickname}님 반가워요!"
                    }
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}