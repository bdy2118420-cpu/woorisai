package com.team6.woorisai

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.team6.woorisai.databinding.LayoutBottomSheetDetailBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class DetailBottomSheet(
    private val title: String,
    private val content: String
) : BottomSheetDialogFragment() {

    private var _binding: LayoutBottomSheetDetailBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = LayoutBottomSheetDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvSheetTitle.text = title
        binding.tvSheetContent.text = content
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}