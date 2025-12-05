package com.team6.woorisai

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.team6.woorisai.databinding.FragmentNormalAnalysisBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class NormalAnalysisFragment : Fragment() {

    private var _binding: FragmentNormalAnalysisBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CompatibilityViewModel by viewModels()
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private var myInfo: Friend? = null
    private var friendsList: List<Friend> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNormalAnalysisBinding.inflate(inflater, container, false)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        return binding.root
    }



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loadMyInfo()
        loadFriendsList()

        AnimationUtils.setBouncyClickEffect(binding.btnAnalyze)
        AnimationUtils.setBouncyClickEffect(binding.btnLoadMyInfo1)
        AnimationUtils.setBouncyClickEffect(binding.btnLoadFriend1)

        // "궁합 분석하기" 버튼 클릭
        binding.btnAnalyze.setOnClickListener {
            val name1 = binding.etUser1Name.text.toString()
            val birth1 = binding.etUser1Birth.text.toString()
            // 🔴 [수정됨] 토글 버튼 ID 참조
            val gender1 = if (binding.toggleUser1Gender.checkedButtonId == R.id.btn_male_1) "1" else "0"

            val name2 = binding.etUser2Name.text.toString()
            val birth2 = binding.etUser2Birth.text.toString()
            // 🔴 [수정됨] 토글 버튼 ID 참조 (오타 제거 완료)
            val gender2 = if (binding.toggleUser2Gender.checkedButtonId == R.id.btn_male_2) "1" else "0"

            if (name1.isEmpty() || birth1.isEmpty() || name2.isEmpty() || birth2.isEmpty()) {
                Toast.makeText(context, "모든 정보를 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (birth1.length != 8 || birth2.length != 8) {
                Toast.makeText(context, "생년월일을 8자리(YYYYMMDD)로 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val year1 = birth1.substring(0, 4)
            val month1 = birth1.substring(4, 6)
            val day1 = birth1.substring(6, 8)

            val year2 = birth2.substring(0, 4)
            val month2 = birth2.substring(4, 6)
            val day2 = birth2.substring(6, 8)

            viewModel.startAnalysis(
                year1, month1, day1, gender1, name1,
                year2, month2, day2, gender2, name2
            )
        }

        viewModel.analysisResult.observe(viewLifecycleOwner) { result ->
            // 🔴 Safe Args가 아직 없으면 [Rebuild Project] 필수
            val action = NormalAnalysisFragmentDirections.actionNormalToResult(
                result.sal0Keywords.toTypedArray(),
                result.sal1Keywords.toTypedArray(),
                result.finalScore,
                result.orgScore,
                result.stressScore ,
                result.user1Name,
                result.user2Name
            )
            findNavController().navigate(action)
        }

        viewModel.errorEvent.observe(viewLifecycleOwner) { errorMessage ->
            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
        }

        // --- 버튼 리스너들 ---
        binding.btnLoadMyInfo1.setOnClickListener {
            myInfo?.let { populateFields(it, 1) }
                ?: Toast.makeText(context, "내 정보를 불러오는 중입니다...", Toast.LENGTH_SHORT).show()
        }
        binding.btnLoadFriend1.setOnClickListener {
            showSelectFriendDialog(1)
        }
        binding.btnLoadMyInfo2.setOnClickListener {
            myInfo?.let { populateFields(it, 2) }
                ?: Toast.makeText(context, "내 정보를 불러오는 중입니다...", Toast.LENGTH_SHORT).show()
        }
        binding.btnLoadFriend2.setOnClickListener {
            showSelectFriendDialog(2)
        }

        binding.btnHome.setOnClickListener {
            findNavController().popBackStack(R.id.navigation_compatibility, false)
        }
    }

    private fun loadMyInfo() {
        val currentUserUid = auth.currentUser?.uid ?: return
        db.collection("users").document(currentUserUid)
            .get()
            .addOnSuccessListener { document ->
                myInfo = document.toObject(Friend::class.java)
            }
            .addOnFailureListener { e ->
                Log.e("NormalAnalysisFragment", "내 정보 불러오기 실패", e)
            }
    }

    private fun loadFriendsList() {
        val currentUserUid = auth.currentUser?.uid ?: return
        db.collection("users").document(currentUserUid)
            .get()
            .addOnSuccessListener { document ->
                if (!document.exists()) return@addOnSuccessListener
                val friendUids = document.get("friends") as? List<String>

                if (friendUids == null || friendUids.isEmpty()) {
                    friendsList = emptyList()
                    return@addOnSuccessListener
                }

                db.collection("users")
                    .whereIn("uid", friendUids)
                    .get()
                    .addOnSuccessListener { querySnapshot ->
                        friendsList = querySnapshot.documents.mapNotNull { doc ->
                            doc.toObject(Friend::class.java)
                        }
                    }
            }
    }

    private fun showSelectFriendDialog(targetUser: Int) {
        if (friendsList.isEmpty()) {
            Toast.makeText(context, "먼저 '친구' 탭에서 친구를 추가하세요.", Toast.LENGTH_SHORT).show()
            return
        }
        val friendNicknames = friendsList.map { it.nickname }.toTypedArray()
        AlertDialog.Builder(requireContext())
            .setTitle("친구 선택")
            .setItems(friendNicknames) { _, which ->
                val selectedFriend = friendsList[which]
                populateFields(selectedFriend, targetUser)
            }
            .setNegativeButton("취소", null)
            .show()
    }

    // 🔴 [수정됨] populateFields 함수 (ToggleGroup 지원)
    private fun populateFields(user: Friend, targetUser: Int) {
        if (targetUser == 1) {
            binding.etUser1Name.setText(user.nickname)
            binding.etUser1Birth.setText(user.birthdate)
            if (user.gender == "1") {
                binding.toggleUser1Gender.check(R.id.btn_male_1)
            } else {
                binding.toggleUser1Gender.check(R.id.btn_female_1)
            }
        } else {
            binding.etUser2Name.setText(user.nickname)
            binding.etUser2Birth.setText(user.birthdate)
            if (user.gender == "1") {
                binding.toggleUser2Gender.check(R.id.btn_male_2)
            } else {
                binding.toggleUser2Gender.check(R.id.btn_female_2)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}