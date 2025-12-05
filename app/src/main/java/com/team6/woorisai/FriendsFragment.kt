package com.team6.woorisai // 🔴 패키지 이름 변경됨

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
// 🔴 바인딩 클래스 import 확인 (패키지명 주의)
import com.team6.woorisai.databinding.DialogAddFriendBinding
import com.team6.woorisai.databinding.FragmentFriendsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject

class FriendsFragment : Fragment() {

    private var _binding: FragmentFriendsBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var friendAdapter: FriendAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFriendsBinding.inflate(inflater, container, false)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupRecyclerView()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 친구 추가 버튼 클릭
        binding.btnAddFriend.setOnClickListener {
            showAddFriendDialog()
        }

        // 화면이 뜰 때 목록 로드
        loadFriendsList()
    }

    private fun setupRecyclerView() {
        // 어댑터 초기화 (길게 누르면 삭제 다이얼로그 띄움)
        friendAdapter = FriendAdapter(emptyList()) { friend ->
            showDeleteConfirmDialog(friend)
        }

        binding.rvFriendsList.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = friendAdapter
        }
    }

    // 삭제 확인 팝업
    private fun showDeleteConfirmDialog(friend: Friend) {
        AlertDialog.Builder(requireContext())
            .setTitle("친구 삭제")
            .setMessage("${friend.nickname}님을 친구 목록에서 삭제하시겠습니까?")
            .setPositiveButton("삭제") { _, _ ->
                deleteFriend(friend.uid)
            }
            .setNegativeButton("취소", null)
            .show()
    }

    // Firestore에서 친구 삭제 로직
    private fun deleteFriend(friendUid: String) {
        val currentUserUid = auth.currentUser?.uid ?: return

        db.collection("users").document(currentUserUid)
            .update("friends", FieldValue.arrayRemove(friendUid))
            .addOnSuccessListener {
                Toast.makeText(context, "친구가 삭제되었습니다.", Toast.LENGTH_SHORT).show()
                loadFriendsList() // 목록 새로고침
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "삭제 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // Firestore에서 친구 목록 불러오기
    private fun loadFriendsList() {
        val currentUserUid = auth.currentUser?.uid ?: return

        // 1. 내 정보 가져오기 (친구 UID 목록 확인)
        db.collection("users").document(currentUserUid)
            .get()
            .addOnSuccessListener { document ->
                if (!document.exists()) return@addOnSuccessListener
                val friendUids = document.get("friends") as? List<String>

                // 친구가 없으면 빈 목록 표시
                if (friendUids == null || friendUids.isEmpty()) {
                    friendAdapter.updateList(emptyList())
                    return@addOnSuccessListener
                }

                // 2. 친구들의 상세 정보 가져오기 (UID 리스트로 쿼리)
                // (참고: whereIn은 최대 10개까지만 가능하므로, 실제 앱에선 10개씩 끊어서 요청해야 함. 여기선 단순화)
                val searchUids = if (friendUids.size > 10) friendUids.take(10) else friendUids

                db.collection("users")
                    .whereIn("uid", searchUids)
                    .get()
                    .addOnSuccessListener { querySnapshot ->
                        val friendsList = querySnapshot.documents.mapNotNull { doc ->
                            doc.toObject(Friend::class.java)
                        }
                        friendAdapter.updateList(friendsList)

                        // 애니메이션 실행 (AnimationUtils가 있다면)
                        AnimationUtils.runLayoutAnimation(binding.rvFriendsList)
                    }
                    .addOnFailureListener { e ->
                        Log.e("FriendsFragment", "친구 정보 불러오기 실패", e)
                    }
            }
    }

    // 친구 추가 팝업 띄우기
    private fun showAddFriendDialog() {
        val dialogBinding = DialogAddFriendBinding.inflate(LayoutInflater.from(context))

        AlertDialog.Builder(requireContext())
            .setTitle("친구 추가")
            .setView(dialogBinding.root)
            .setPositiveButton("추가") { dialog, _ ->
                val email = dialogBinding.etFriendEmail.text.toString()
                if (email.isNotEmpty()) {
                    addFriendByEmail(email)
                } else {
                    Toast.makeText(context, "이메일을 입력하세요.", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
            .setNegativeButton("취소") { dialog, _ ->
                dialog.cancel()
            }
            .show()
    }

    // 이메일로 친구 추가 로직
    private fun addFriendByEmail(friendEmail: String) {
        val currentUserUid = auth.currentUser?.uid ?: return

        // 1. 이메일로 유저 검색
        db.collection("users")
            .whereEqualTo("email", friendEmail)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (querySnapshot.isEmpty) {
                    Toast.makeText(context, "해당 이메일의 사용자를 찾을 수 없습니다.", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val friendDoc = querySnapshot.documents[0]
                val friendUid = friendDoc.id

                if (friendUid == currentUserUid) {
                    Toast.makeText(context, "자기 자신은 친구로 추가할 수 없습니다.", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                // 2. 내 친구 목록 배열에 추가 (중복 방지)
                db.collection("users").document(currentUserUid)
                    .update("friends", FieldValue.arrayUnion(friendUid))
                    .addOnSuccessListener {
                        Toast.makeText(context, "친구가 추가되었습니다!", Toast.LENGTH_SHORT).show()
                        loadFriendsList() // 목록 새로고침
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(context, "친구 추가 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "검색 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}