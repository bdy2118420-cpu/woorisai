package com.team6.woorisai

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.team6.woorisai.databinding.FragmentResultBinding
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

class ResultFragment : Fragment() {

    private var _binding: FragmentResultBinding? = null
    private val binding get() = _binding!!

    // Safe Args로 전달받은 데이터 (점수, 키워드, 닉네임 등)
    private val args: ResultFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. 점수 설정 (카운팅 애니메이션 적용)
        // 초기값은 0으로 시작해서 목표 점수까지 올라갑니다.
        AnimationUtils.animateScore(binding.tvCompatibilityScore, 0, args.finalScore.toInt())
        AnimationUtils.animateScore(binding.tvStressScore, 0, args.stressScore.toInt())

        // 2. 키워드 설정 (닉네임 포함, strings.xml 리소스 사용)
        val keywords1 = args.sal0Keywords.joinToString(" ") { "#$it" }
        val keywords2 = args.sal1Keywords.joinToString(" ") { "#$it" }

        // "OOO의 성격" 형태로 포맷팅
        binding.tvUser1Keywords.text = getString(R.string.keyword_title_format, args.user1Name, keywords1)
        binding.tvUser2Keywords.text = getString(R.string.keyword_title_format, args.user2Name, keywords2)

        // 3. 메인 타이틀(키워드) 설정 (예: 💖 영혼의 단짝)
        val mainKeyword = AnalysisContent.getKeyword(args.finalScore, args.stressScore)
        binding.tvMainTitle.text = mainKeyword

        // 4. 결과 이미지 설정 (25가지 중 하나)
        val imageResId = AnalysisContent.getResultImage(args.finalScore, args.stressScore)
        binding.imgRelation.setImageResource(imageResId)

        // 5. 액션바 설정 (뒤로가기 버튼 활성화)
        (activity as? AppCompatActivity)?.supportActionBar?.apply {
            title = "분석 결과"
            setDisplayHomeAsUpEnabled(true)
        }

        // --- 애니메이션 효과 적용 ---

        // 화면 요소들이 순차적으로 아래에서 위로 등장
        AnimationUtils.slideUp(binding.tvAppTitle, 600, 0)
        AnimationUtils.slideUp(binding.cardPersona, 800, 200)
        AnimationUtils.slideUp(binding.btnDetailAnalysis, 800, 400)
        AnimationUtils.slideUp(binding.llActions, 800, 500)

        // 버튼들에 쫀득한 터치감(Bouncy Effect) 적용
        AnimationUtils.setBouncyClickEffect(binding.btnDetailAnalysis)
        AnimationUtils.setBouncyClickEffect(binding.btnSaveImage)
        AnimationUtils.setBouncyClickEffect(binding.btnShareSns)
        AnimationUtils.setBouncyClickEffect(binding.btnHome)

        // --- 버튼 클릭 리스너 설정 ---

        // 홈 버튼: 메인 화면으로 돌아가기
        binding.btnHome.setOnClickListener {
            findNavController().popBackStack(R.id.navigation_compatibility, false)
        }

        // 툴팁 버튼: 스트레스 점수 설명 (커스텀 토스트)
        binding.btnTooltipStress.setOnClickListener {
            showCustomToast(getString(R.string.tooltip_message))
        }

        // 상세 분석 내용 보기: BottomSheet 팝업 띄우기
        binding.btnDetailAnalysis.setOnClickListener {
            val compScore = args.finalScore
            val stressScore = args.stressScore

            // 점수에 맞는 제목과 상세 설명을 가져옴
            val (title, content) = AnalysisContent.getResultText(compScore, stressScore)

            val bottomSheet = DetailBottomSheet(title, content)
            bottomSheet.show(parentFragmentManager, "DetailBottomSheet")
        }

        // 이미지 저장 버튼: 갤러리에 저장
        binding.btnSaveImage.setOnClickListener {
            val bitmap = getBitmapFromView(binding.cardPersona)
            saveImageToGallery(bitmap)
        }

        // SNS 공유 버튼: 다른 앱으로 공유
        binding.btnShareSns.setOnClickListener {
            val bitmap = getBitmapFromView(binding.cardPersona)
            shareImage(bitmap)
        }
    }

    // --- 헬퍼 함수들 ---

    // 뷰(카드)를 비트맵 이미지로 변환
    private fun getBitmapFromView(view: View): Bitmap {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bgDrawable = view.background
        if (bgDrawable != null) bgDrawable.draw(canvas) else canvas.drawColor(android.graphics.Color.WHITE)
        view.draw(canvas)
        return bitmap
    }

    // 이미지를 갤러리에 저장
    private fun saveImageToGallery(bitmap: Bitmap) {
        val filename = "woorisai_${System.currentTimeMillis()}.jpg"
        var fos: OutputStream? = null

        try {
            val contentResolver = requireContext().contentResolver

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Android 10 이상: MediaStore 사용
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/WooriSai")
                }
                val imageUri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                fos = imageUri?.let { contentResolver.openOutputStream(it) }
            } else {
                // Android 9 이하: 외부 저장소 직접 접근
                val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val image = File(imagesDir, filename)
                fos = FileOutputStream(image)
            }

            fos?.use {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)
                showCustomToast("갤러리에 저장되었습니다!")
            }

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "저장 실패: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // 이미지를 공유 (임시 파일 생성 후 FileProvider 사용)
    private fun shareImage(bitmap: Bitmap) {
        try {
            val cachePath = File(requireContext().cacheDir, "images")
            cachePath.mkdirs()
            val stream = FileOutputStream("$cachePath/share_image.png")
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            val newFile = File(cachePath, "share_image.png")
            val contentUri = FileProvider.getUriForFile(
                requireContext(),
                "com.example.prototype1.fileprovider", // AndroidManifest와 일치해야 함
                newFile
            )

            if (contentUri != null) {
                val shareIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    setDataAndType(contentUri, requireContext().contentResolver.getType(contentUri))
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    type = "image/png"
                }
                startActivity(Intent.createChooser(shareIntent, "궁합 결과 공유하기"))
            }

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "공유 실패: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}