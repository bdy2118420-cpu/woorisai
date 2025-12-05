package com.team6.woorisai

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
// 🔴 [중요] 바인딩 클래스가 올바르게 import 되어야 합니다.
import com.team6.woorisai.databinding.FragmentCelebAnalysisBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CelebAnalysisFragment : Fragment() {

    private var _binding: FragmentCelebAnalysisBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CompatibilityViewModel by viewModels()
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var selectedCeleb: Celebrity? = null
    private var celebList: List<Celebrity> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // 🔴 [중요] XML 파일명(fragment_celeb_analysis.xml)과 일치하는 바인딩 클래스
        _binding = FragmentCelebAnalysisBinding.inflate(inflater, container, false)
        return binding.root // 🔴 View 객체 반환 (File 오류 해결)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loadCelebsFromDB()

        // 내 정보 불러오기 버튼
        binding.btnLoadMyInfo.setOnClickListener {
            loadMyInfo()
        }

        // 유명인 선택 카드 클릭
        binding.cardSelectCeleb.setOnClickListener {
            showCelebSelectionDialog()
        }

        // 분석 버튼 클릭
        binding.btnAnalyze.setOnClickListener {
            val name1 = binding.etUser1Name.text.toString()
            val birth1 = binding.etUser1Birth.text.toString()
            val gender1 = if (binding.toggleUser1Gender.checkedButtonId == R.id.btn_male_1) "1" else "0"

            val celeb = selectedCeleb

            if (name1.isEmpty() || birth1.isEmpty() || celeb == null) {
                Toast.makeText(context, "내 정보와 유명인을 모두 선택해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (birth1.length != 8) {
                Toast.makeText(context, "생년월일을 8자리로 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 유명인과 분석 시작
            viewModel.startAnalysis(
                year1 = birth1.substring(0, 4),
                month1 = birth1.substring(4, 6),
                day1 = birth1.substring(6, 8),
                gender1str = gender1,
                nickname1 = name1,
                year2 = celeb.birthdate.substring(0, 4),
                month2 = celeb.birthdate.substring(4, 6),
                day2 = celeb.birthdate.substring(6, 8),
                gender2str = celeb.gender,
                nickname2 = celeb.name
            )
        }

        viewModel.analysisResult.observe(viewLifecycleOwner) { result ->
            // Safe Args가 생성되어야 이 코드가 작동합니다 (Rebuild 필수)
            val action = CelebAnalysisFragmentDirections.actionCelebToResult(
                result.sal0Keywords.toTypedArray(),
                result.sal1Keywords.toTypedArray(),
                result.finalScore,
                result.orgScore,
                result.stressScore,
                result.user1Name,
                result.user2Name
            )
            findNavController().navigate(action)
        }

        viewModel.errorEvent.observe(viewLifecycleOwner) {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
        }
        binding.btnHome.setOnClickListener {
            findNavController().popBackStack(R.id.navigation_compatibility, false)
        }
    }

    private fun loadCelebsFromDB() {
        db.collection("Celebrities").get()
            .addOnSuccessListener { result ->
                celebList = result.documents.mapNotNull { it.toObject(Celebrity::class.java) }
            }
    }

    private fun showCelebSelectionDialog() {
        if (celebList.isEmpty()) {
            Toast.makeText(context, "유명인 목록을 불러오는 중입니다.", Toast.LENGTH_SHORT).show()
            loadCelebsFromDB()
            return
        }

        val names = celebList.map { it.name }.toTypedArray()
        AlertDialog.Builder(requireContext())
            .setTitle("유명인 선택")
            .setItems(names) { _, which ->
                selectedCeleb = celebList[which]
                updateCelebUI()
            }
            .show()
    }

    private fun updateCelebUI() {
        selectedCeleb?.let {
            binding.tvSelectedCelebName.text = it.name
            binding.tvSelectedCelebInfo.text = "${it.birthdate} | ${if(it.gender=="1") "남성" else "여성"}"
            // 선택됨 강조 효과
            binding.cardSelectCeleb.strokeColor = resources.getColor(R.color.bg_gradient_end, null)
            binding.cardSelectCeleb.strokeWidth = 3
        }
    }

    private fun loadMyInfo() {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).get().addOnSuccessListener {
            val user = it.toObject(Friend::class.java) ?: return@addOnSuccessListener
            binding.etUser1Name.setText(user.nickname)
            binding.etUser1Birth.setText(user.birthdate)
            if (user.gender == "1") binding.toggleUser1Gender.check(R.id.btn_male_1)
            else binding.toggleUser1Gender.check(R.id.btn_female_1)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}