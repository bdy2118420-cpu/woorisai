package com.team6.woorisai

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.team6.woorisai.databinding.FragmentLeaderboardBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class LeaderboardFragment : Fragment() {

    private var _binding: FragmentLeaderboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var leaderboardAdapter: LeaderboardAdapter

    private var currentSortField: String = "finalScore"
    private var currentSortDirection: Query.Direction = Query.Direction.DESCENDING
    private var myFriendUids: List<String> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLeaderboardBinding.inflate(inflater, container, false)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()
        setupRecyclerView()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        fetchMyFriends()

        binding.toggleGroupSort.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener

            when (checkedId) {
                R.id.btn_sort_by_final_score -> {
                    currentSortField = "finalScore"
                    currentSortDirection = Query.Direction.DESCENDING
                }
                R.id.btn_sort_by_stress_score -> {
                    currentSortField = "stressScore"
                    currentSortDirection = Query.Direction.ASCENDING
                }
            }
            loadLeaderboard()
        }

        binding.switchShowFriends.setOnCheckedChangeListener { _, _ ->
            loadLeaderboard()
        }
    }

    private fun fetchMyFriends() {
        val myUid = auth.currentUser?.uid ?: return

        db.collection("users").document(myUid).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    myFriendUids = document.get("friends") as? List<String> ?: emptyList()
                }
                loadLeaderboard()
            }
            .addOnFailureListener {
                loadLeaderboard()
            }
    }

    private fun setupRecyclerView() {
        // 🔴 [수정됨] 어댑터 생성 시 클릭 리스너(lambda) 전달
        leaderboardAdapter = LeaderboardAdapter(emptyList(), currentSortField) { history ->
            // 클릭 시 실행될 코드: 결과 화면으로 이동
            navigateToResult(history)
        }

        binding.rvLeaderboardList.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = leaderboardAdapter
            // 리스트 애니메이션 적용
            AnimationUtils.runLayoutAnimation(this)
        }
    }

    // 🔴 [추가됨] 결과 화면으로 이동하는 함수
    private fun navigateToResult(history: AnalysisHistory) {
        val action = LeaderboardFragmentDirections.actionLeaderboardToResult(
            finalScore = history.finalScore,
            orgScore = history.orgScore,
            sal0Keywords = history.sal0Keywords.toTypedArray(),
            sal1Keywords = history.sal1Keywords.toTypedArray(),
            stressScore = history.stressScore,
            user1Name = history.requesterNickname,
            user2Name = history.targetNickname
        )
        findNavController().navigate(action)
    }

    private fun loadLeaderboard() {
        val myUid = auth.currentUser?.uid ?: return
        val targetUids = mutableListOf<String>()
        targetUids.add(myUid)

        if (binding.switchShowFriends.isChecked) {
            targetUids.addAll(myFriendUids)
        }

        val safeTargetUids = if (targetUids.size > 10) targetUids.take(10) else targetUids

        db.collection("AnalysisHistory")
            .whereIn("requesterUid", safeTargetUids)
            .orderBy(currentSortField, currentSortDirection)
            .limit(20)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val leaderboardList = querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(AnalysisHistory::class.java)
                }

                updateTop3UI(leaderboardList)

                if (leaderboardList.size > 3) {
                    leaderboardAdapter.updateList(
                        leaderboardList.subList(3, leaderboardList.size),
                        currentSortField
                    )
                } else {
                    leaderboardAdapter.updateList(emptyList(), currentSortField)
                }

                // 데이터 로드 후 애니메이션 재실행
                AnimationUtils.runLayoutAnimation(binding.rvLeaderboardList)
            }
            .addOnFailureListener { e ->
                Log.e("LeaderboardFragment", "리더보드 불러오기 실패", e)
            }
    }

    private fun updateTop3UI(list: List<AnalysisHistory>) {
        val getScoreText = { user: AnalysisHistory ->
            val score = if (currentSortField == "finalScore") user.finalScore else user.stressScore
            "${score.toInt()}점"
        }
        val getNameText = { user: AnalysisHistory ->
            "${user.requesterNickname}\n&\n${user.targetNickname}"
        }

        if (list.isNotEmpty()) {
            binding.tvRank1.text = "1위\n${getNameText(list[0])}\n${getScoreText(list[0])}"
            // 🔴 [추가] 1등 클릭 시에도 이동
            binding.tvRank1.setOnClickListener { navigateToResult(list[0]) }
        } else {
            binding.tvRank1.text = "1위\n-\n-"
        }

        if (list.size >= 2) {
            binding.tvRank2.text = "2위\n${getNameText(list[1])}\n${getScoreText(list[1])}"
            // 🔴 [추가] 2등 클릭 시에도 이동
            binding.tvRank2.setOnClickListener { navigateToResult(list[1]) }
        } else {
            binding.tvRank2.text = "2위\n-\n-"
        }

        if (list.size >= 3) {
            binding.tvRank3.text = "3위\n${getNameText(list[2])}\n${getScoreText(list[2])}"
            // 🔴 [추가] 3등 클릭 시에도 이동
            binding.tvRank3.setOnClickListener { navigateToResult(list[2]) }
        } else {
            binding.tvRank3.text = "3위\n-\n-"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}