package com.team6.woorisai // 🔴 패키지 이름 변경됨

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.team6.woorisai.databinding.ItemFriendBinding // 🔴 바인딩 import 확인

// 친구 목록 어댑터
// onItemLongClick: 아이템을 길게 눌렀을 때 실행할 함수 (삭제 기능용)
class FriendAdapter(
    private var friendList: List<Friend>,
    private val onItemLongClick: (Friend) -> Unit
) : RecyclerView.Adapter<FriendAdapter.FriendViewHolder>() {

    inner class FriendViewHolder(private val binding: ItemFriendBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(friend: Friend) {
            binding.tvFriendNickname.text = friend.nickname
            binding.tvFriendEmail.text = friend.email

            // 길게 누르기 리스너 설정
            binding.root.setOnLongClickListener {
                onItemLongClick(friend)
                true // 이벤트 소비 (일반 클릭과 겹치지 않게 함)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FriendViewHolder {
        val binding = ItemFriendBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FriendViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FriendViewHolder, position: Int) {
        holder.bind(friendList[position])
    }

    override fun getItemCount(): Int {
        return friendList.size
    }

    // 데이터 갱신용 함수
    fun updateList(newList: List<Friend>) {
        friendList = newList
        notifyDataSetChanged()
    }
}