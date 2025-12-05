package com.team6.woorisai

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.team6.woorisai.databinding.ItemLeaderboardRankBinding

class LeaderboardAdapter(
    private var analysisList: List<AnalysisHistory>,
    private var currentSortField: String = "finalScore",
    // 🔴 [추가됨] 클릭 이벤트를 처리할 람다 함수
    private val onItemClick: (AnalysisHistory) -> Unit
) :
    RecyclerView.Adapter<LeaderboardAdapter.LeaderboardViewHolder>() {

    inner class LeaderboardViewHolder(private val binding: ItemLeaderboardRankBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(history: AnalysisHistory, rank: Int) {
            binding.tvRank.text = rank.toString()
            binding.tvRankNames.text = "${history.requesterNickname} & ${history.targetNickname}"

            val scoreToShow = if (currentSortField == "finalScore") {
                history.finalScore
            } else {
                history.stressScore
            }
            binding.tvRankScore.text = "${scoreToShow.toInt()}점"

            // 🔴 [추가됨] 아이템 클릭 시 리스너 실행
            binding.root.setOnClickListener {
                onItemClick(history)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LeaderboardViewHolder {
        val binding = ItemLeaderboardRankBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LeaderboardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LeaderboardViewHolder, position: Int) {
        holder.bind(analysisList[position], position + 1)
    }

    override fun getItemCount(): Int {
        return analysisList.size
    }

    fun updateList(newList: List<AnalysisHistory>, sortBy: String) {
        analysisList = newList
        currentSortField = sortBy
        notifyDataSetChanged()
    }
}
