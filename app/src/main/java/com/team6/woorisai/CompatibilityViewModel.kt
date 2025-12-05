package com.team6.woorisai

import android.app.Application
import android.content.res.AssetFileDescriptor
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.tensorflow.lite.Interpreter
import retrofit2.Retrofit
import retrofit2.converter.simplexml.SimpleXmlConverterFactory
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

class CompatibilityViewModel(application: Application) : AndroidViewModel(application) {

    // --- 1. 설정 및 변수 ---
    private val KASI_API_KEY: String
    private val kasiApi: KasiApiService
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    private lateinit var skyInterpreter: Interpreter
    private lateinit var earthInterpreter: Interpreter

    // 🔴 [복구됨] cal.csv 데이터를 담을 리스트
    private var calendarData: List<List<Double>> = emptyList()

    // 천간/지지 매핑
    private val skyMap = mapOf("갑" to 1, "을" to 2, "병" to 3, "정" to 4, "무" to 5, "기" to 6, "경" to 7, "신" to 8, "임" to 9, "계" to 10)
    private val earthMap = mapOf("자" to 1, "축" to 2, "인" to 3, "묘" to 4, "진" to 5, "사" to 6, "오" to 7, "미" to 8, "신" to 9, "유" to 10, "술" to 11, "해" to 12)

    // 점수 계산 상수
    private val p1=8.0; private val p11=9.5; private val p2=7.0; private val p21=8.2; private val p3=6.0
    private val p41=10.0; private val p42=8.0; private val p43=6.0; private val p5=8.0; private val p6=8.0
    private val p7=0.0; private val p71=10.0; private val p81=10.0; private val p82=6.0; private val p83=4.0

    private val salKeywords = listOf("예민/직감", "불안/갈등", "고독/오해", "충돌/변화", "자존심/인내", "구속/답답함", "경쟁/승부욕", "고집/독립심")

    data class SajuResult(
        val finalScore: Float, val stressScore: Float, val orgScore: Float,
        val sal0Keywords: List<String>, val sal1Keywords: List<String>,
        val user1Name: String, val user2Name: String
    )

    private val _analysisResult = MutableLiveData<SajuResult>()
    val analysisResult: LiveData<SajuResult> = _analysisResult
    private val _errorEvent = MutableLiveData<String>()
    val errorEvent: LiveData<String> = _errorEvent

    init {
        val context = getApplication<Application>().applicationContext
        KASI_API_KEY = context.getString(R.string.kasi_api_key)

        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
        val client = OkHttpClient.Builder().addInterceptor(logging).build()
        val retrofit = Retrofit.Builder()
            .baseUrl("https://apis.data.go.kr/")
            .client(client)
            .addConverterFactory(SimpleXmlConverterFactory.create())
            .build()
        kasiApi = retrofit.create(KasiApiService::class.java)

        viewModelScope.launch {
            // 🔴 [복구됨] 앱 시작 시 cal.csv와 모델 로드
            loadCalCsv()
            loadTfliteModels()
        }
    }

    // 🔴 [복구됨] cal.csv 파일 로드 함수
    private suspend fun loadCalCsv() = withContext(Dispatchers.IO) {
        try {
            val context = getApplication<Application>().applicationContext
            val inputStream = context.assets.open("cal.csv")
            calendarData = inputStream.bufferedReader().useLines { lines ->
                lines.drop(1).map { line ->
                    line.split(',').map { it.toDoubleOrNull() ?: 0.0 }
                }.toList()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            _errorEvent.postValue("cal.csv 로드 실패: ${e.message}")
        }
    }

    private suspend fun loadTfliteModels() = withContext(Dispatchers.IO) {
        try {
            skyInterpreter = Interpreter(loadModelFile("sky3000.tflite"))
            earthInterpreter = Interpreter(loadModelFile("earth3000.tflite"))
        } catch (e: IOException) { e.printStackTrace() }
    }

    @Throws(IOException::class)
    private fun loadModelFile(filename: String): ByteBuffer {
        val context = getApplication<Application>().applicationContext
        val fileDescriptor: AssetFileDescriptor = context.assets.openFd(filename)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel: java.nio.channels.FileChannel = inputStream.channel
        val startOffset: Long = fileDescriptor.startOffset
        val declaredLength: Long = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    // 🔴 [복구 및 수정됨] CSV 기반 달력 계산 로직 (Int 변환 적용으로 오류 해결)
    private fun getCalendar(year: Int, month: Int, day: Int): List<Int> {
        val y = year; val m = month; val d = day; val h = 12; val minute = 0
        val n1 = y * 100 + m
        val n2 = d * 10000 + h * 100 + minute

        // 1904년 기준 인덱스 안전장치
        if (y - 1904 < 0 || y - 1904 >= calendarData.size) return listOf(1, 1, 1, 1)
        val row = calendarData[y - 1904]

        // Double -> Int 변환 (필수)
        val d_y = row[3].toInt(); val e_y = row[4].toInt(); val f_y = row[5].toInt(); val g_y = row[6].toInt()
        val h_y = row[7].toInt(); val i_y = row[8].toInt(); val j_y = row[9].toInt(); val k_y = row[10].toInt()
        val l_y = row[11].toInt(); val m_y = row[12].toInt(); val n_y = row[13].toInt(); val o_y = row[14].toInt()
        val p_y = row[15].toInt(); val q_y = row[16].toInt(); val r_y = row[17].toInt(); val s_y = row[18].toInt()
        val t_y = row[19].toInt(); val u_y = row[20].toInt(); val v_y = row[21].toInt(); val w_y = row[22].toInt()
        val x_y = row[23].toInt(); val y_y = row[24].toInt(); val b_y = row[1].toInt(); val c_y = row[2].toInt()

        val ry = (y - 1904) % 10
        var ys = ry + 1
        if (n1 < d_y) ys -= 1
        if (n1 == d_y && n2 < e_y) ys -= 1
        if (ys == 0) ys = 10

        val ry2 = (y - 1990) % 12
        var yg = when(ry2) {
            0 -> 3; 1 -> 4; 2 -> 5; 3 -> 6; 4 -> 7; 5 -> 8;
            6 -> 9; 7 -> 10; 8 -> 11; 9 -> 12; 10 -> 1; 11 -> 2; else -> 0
        }
        if (n1 < d_y) yg -= 1
        if (n1 == d_y && n2 < e_y) yg -= 1
        if (yg == 0) yg = 12

        var mg = 0
        if (n1 == b_y) { mg = if (n2 < c_y) 11 else 12 }
        else if (n1 == d_y) { mg = if (n2 < e_y) 12 else 1 }
        else if (n1 == f_y) { mg = if (n2 < g_y) 1 else 2 }
        else if (n1 == h_y) { mg = if (n2 < i_y) 2 else 3 }
        else if (n1 == j_y) { mg = if (n2 < k_y) 3 else 4 }
        else if (n1 == l_y) { mg = if (n2 < m_y) 4 else 5 }
        else if (n1 == n_y) { mg = if (n2 < o_y) 5 else 6 }
        else if (n1 == p_y) { mg = if (n2 < q_y) 6 else 7 }
        else if (n1 == r_y) { mg = if (n2 < s_y) 7 else 8 }
        else if (n1 == t_y) { mg = if (n2 < u_y) 8 else 9 }
        else if (n1 == v_y) { mg = if (n2 < w_y) 9 else 10 }
        else if (n1 == x_y) { mg = if (n2 < y_y) 10 else 11 }

        var ms = when(ys) {
            1, 6 -> 3 + (mg - 1); 2, 7 -> 5 + (mg - 1); 3, 8 -> 7 + (mg - 1);
            4, 9 -> 9 + (mg - 1); 5, 10 -> 1 + (mg - 1); else -> 0
        }
        if (ms > 10) ms -= 10

        yg += 2; if (yg == 13) yg = 1; if (yg == 14) yg = 2
        mg += 2; if (mg == 13) mg = 1; if (mg == 14) mg = 2

        // 결과: [년천, 년지, 월천, 월지] (숫자)
        return listOf(ys, yg, ms, mg)
    }

    // 일주(Day) 파싱용 헬퍼 함수
    private fun parseDayGanji(ganjiStr: String?): Pair<Int, Int> {
        if (ganjiStr == null || ganjiStr.length < 2) return Pair(1, 1)
        val skyChar = ganjiStr[0].toString()
        val earthChar = ganjiStr[1].toString()
        return Pair(skyMap[skyChar] ?: 1, earthMap[earthChar] ?: 1)
    }

    private fun getOneHot(target: Int, nbClasses: Int): FloatArray {
        val res = FloatArray(nbClasses)
        if (target in 1..nbClasses) res[target - 1] = 1.0f
        return res
    }

    private fun calculateSky(i: Int, j: Int): Float {
        val inputBuffer = ByteBuffer.allocateDirect(1 * 20 * 4).apply { order(ByteOrder.nativeOrder()) }
        val s = getOneHot(i, 10) + getOneHot(j, 10)
        for (v in s) inputBuffer.putFloat(v)
        val outputBuffer = ByteBuffer.allocateDirect(4).apply { order(ByteOrder.nativeOrder()) }
        skyInterpreter.run(inputBuffer, outputBuffer)
        outputBuffer.rewind()
        return outputBuffer.float
    }

    private fun calculateEarth(i: Int, j: Int): Float {
        val inputBuffer = ByteBuffer.allocateDirect(1 * 24 * 4).apply { order(ByteOrder.nativeOrder()) }
        val s = getOneHot(i, 12) + getOneHot(j, 12)
        for (v in s) inputBuffer.putFloat(v)
        val outputBuffer = ByteBuffer.allocateDirect(4).apply { order(ByteOrder.nativeOrder()) }
        earthInterpreter.run(inputBuffer, outputBuffer)
        outputBuffer.rewind()
        return outputBuffer.float
    }

    private fun getSalKeywords(sal: List<Double>): List<String> {
        val keywords = mutableListOf<String>()
        sal.forEachIndexed { index, value ->
            if (value > 0) keywords.add(salKeywords[index])
        }
        if (keywords.isEmpty()) {
            val positiveKeywords = listOf("다정다감", "성실함", "배려심", "평화주의", "센스쟁이", "리더십", "긍정왕")
            keywords.addAll(positiveKeywords.shuffled().take(3))
        }
        return keywords
    }

    // 사주 벌점 규칙 적용
    private fun applySajuRules(
        token0: List<Int>, token1: List<Int>,
        gender0: Int, gender1: Int, initialScore: Float
    ): Pair<Double, List<List<Double>>> {
        var score = initialScore.toDouble()
        // token: [0=년천, 1=년지, 2=월천, 3=월지, 4=일천, 5=일지]
        val a1 = token0[1]; val a2 = token0[3]; val a3 = token0[5]
        val b1 = token1[1]; val b2 = token1[3]; val b3 = token1[5]
        val sal0 = MutableList(8) { 0.0 }
        val sal1 = MutableList(8) { 0.0 }

        // Rule 0
        if (a3==3) {
            if (a1==6 || a1==9) { if (gender0==1) { score -= p1; sal0[0] += p1 } else { score -= p11; sal0[0] += p11 } }
            if (a2==6 || a2==9) { if (gender0==1) { score -= p1; sal0[0] += p1 } else { score -= p11; sal0[0] += p11 } }
        }
        if (a3==7) {
            if (a1==2 || a1==5 || a1==7) { if (gender0==1) { score -= p1; sal0[0] += p1 } else { score -= p11; sal0[0] += p11 } }
            if (a2==2 || a2==5 || a2==7) { if (gender0==1) { score -= p1; sal0[0] += p1 } else { score -= p11; sal0[0] += p11 } }
        }
        if (a3==2) {
            if (a1==7 || a1==8 || a1==11) { if (gender0==1) { score -= p1; sal0[0] += p1 } else { score -= p11; sal0[0] += p11 } }
            if (a2==7 || a2==8 || a2==11) { if (gender0==1) { score -= p1; sal0[0] += p1 } else { score -= p11; sal0[0] += p11 } }
        }
        if (b3==3) {
            if (b1==6 || b1==9) { if (gender1==1) { score -= p1; sal1[0] += p1 } else { score -= p11; sal1[0] += p11 } }
            if (b2==6 || b2==9) { if (gender1==1) { score -= p1; sal1[0] += p1 } else { score -= p11; sal1[0] += p11 } }
        }
        if (b3==7) {
            if (b1==2 || b1==5 || b1==7) { if (gender1==1) { score -= p1; sal1[0] += p1 } else { score -= p11; sal1[0] += p11 } }
            if (b2==2 || b2==5 || b2==7) { if (gender1==1) { score -= p1; sal1[0] += p1 } else { score -= p11; sal1[0] += p11 } }
        }
        if (b3==2) {
            if (b1==7 || b1==8 || b1==11) { if (gender1==1) { score -= p1; sal1[0] += p1 } else { score -= p11; sal1[0] += p11 } }
            if (b2==7 || b2==8 || b2==11) { if (gender1==1) { score -= p1; sal1[0] += p1 } else { score -= p11; sal1[0] += p11 } }
        }

        // Rule 1
        if (a3==1) { if (a1==10 || a2==10) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==2) { if (a1==7 || a2==7) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==3) { if (a1==8 || a2==8) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==4) { if (a1==9 || a2==9) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==5) { if (a1==12 || a2==12) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==6) { if (a1==11 || a2==11) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==7) { if (a1==2 || a2==2) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==8) { if (a1==3 || a2==3) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==9) { if (a1==4 || a2==4) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==10) { if (a1==1 || a2==1) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==11) { if (a1==6 || a2==6) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (a3==12) { if (a1==5 || a2==5) { if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 } } }
        if (b3==1) { if (b1==10 || b2==10) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==2) { if (b1==7 || b2==7) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==3) { if (b1==8 || b2==8) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==4) { if (b1==9 || b2==9) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==5) { if (b1==12 || b2==12) { score -= p2; sal1[1] += p2 } }
        if (b3==6) { if (b1==11 || b2==11) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==7) { if (b1==2 || b2==2) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==8) { if (b1==3 || b2==3) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==9) { if (b1==4 || b2==4) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==10) { if (b1==1 || b2==1) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==11) { if (b1==6 || b2==6) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }
        if (b3==12) { if (b1==5 || b2==5) { if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 } } }

        if ((a1==1 && a2==10) || (a1==2 && a2==7) || (a1==3 && a2==8) || (a1==4 && a2==9) || (a1==5 && a2==12) || (a1==6 && a2==11) || (a1==10 && a2==1) || (a1==7 && a2==2) || (a1==8 && a2==3) || (a1==9 && a2==4) || (a1==12 && a2==5) || (a1==11 && a2==6)) {
            if (gender0==1) { score -= p2; sal0[1] += p2 } else { score -= p21; sal0[1] += p21 }
        }
        if ((b1==1 && b2==10) || (b1==2 && b2==7) || (b1==3 && b2==8) || (b1==4 && b2==9) || (b1==5 && b2==12) || (b1==6 && b2==11) || (b1==10 && b2==1) || (b1==7 && b2==2) || (b1==8 && b2==3) || (b1==9 && b2==4) || (b1==12 && b2==5) || (b1==11 && b2==6)) {
            if (gender1==1) { score -= p2; sal1[1] += p2 } else { score -= p21; sal1[1] += p21 }
        }

        // Rule 2
        listOf(a1, a2, a3).forEach { valA ->
            listOfNotNull(a1, a2, a3).filter { it != valA }.forEach { valB ->
                if ((valA == 1 && valB == 8) || (valA == 2 && valB == 7) || (valA == 3 && valB == 10) || (valA == 4 && valB == 9) || (valA == 5 && valB == 12) || (valA == 6 && valB == 11) || (valA == 7 && valB == 2) || (valA == 8 && valB == 1) || (valA == 9 && valB == 4) || (valA == 10 && valB == 3) || (valA == 11 && valB == 6) || (valA == 12 && valB == 5)) {
                    score -= p3; sal0[2] += p3
                }
            }
        }
        listOf(b1, b2, b3).forEach { valA ->
            listOfNotNull(b1, b2, b3).filter { it != valA }.forEach { valB ->
                if ((valA == 1 && valB == 8) || (valA == 2 && valB == 7) || (valA == 3 && valB == 10) || (valA == 4 && valB == 9) || (valA == 5 && valB == 12) || (valA == 6 && valB == 11) || (valA == 7 && valB == 2) || (valA == 8 && valB == 1) || (valA == 9 && valB == 4) || (valA == 10 && valB == 3) || (valA == 11 && valB == 6) || (valA == 12 && valB == 5)) {
                    score -= p3; sal1[2] += p3
                }
            }
        }

        // Rule 3
        if (Math.abs(a3-a2) == 6) { score -= p41; sal0[3] += p41 }
        if (Math.abs(a3-a1) == 6) { score -= p42; sal0[3] += p42 }
        if (Math.abs(a1-a2) == 6) { score -= p43; sal0[3] += p43 }
        if (Math.abs(b3-b2) == 6) { score -= p41; sal1[3] += p41 }
        if (Math.abs(b3-b1) == 6) { score -= p42; sal1[3] += p42 }
        if (Math.abs(b1-b2) == 6) { score -= p43; sal1[3] += p43 }

        // Rule 4
        if (a3==1) { if (a1==4 || a2==4) { score -= p5; sal0[4] += p5 } }
        if (a3==2) { if (a1==11 || a2==11) { score -= p5; sal0[4] += p5 } }
        if (a3==3) { if (a1==6 || a2==6) { score -= p5; sal0[4] += p5 } }
        if (a3==4) { if (a1==1 || a2==1) { score -= p5; sal0[4] += p5 } }
        if (a3==6) { if (a1==9 || a2==9) { score -= p5; sal0[4] += p5 } }
        if (a3==8) { if (a1==11 || a2==11) { score -= p5; sal0[4] += p5 } }
        if (a3==9) { if (a1==6 || a2==6) { score -= p5; sal0[4] += p5 } }
        if (a3==11) { if (a1==8 || a2==8) { score -= p5; sal0[4] += p5 } }
        if (b3==1) { if (b1==4 || b2==4) { score -= p5; sal1[4] += p5 } }
        if (b3==2) { if (b1==11 || b2==11) { score -= p5; sal1[4] += p5 } }
        if (b3==3) { if (b1==6 || b2==6) { score -= p5; sal1[4] += p5 } }
        if (b3==4) { if (b1==1 || b2==1) { score -= p5; sal1[4] += p5 } }
        if (b3==6) { if (b1==9 || b2==9) { score -= p5; sal1[4] += p5 } }
        if (b3==8) { if (b1==11 || b2==11) { score -= p5; sal1[4] += p5 } }
        if (b3==9) { if (b1==6 || b2==6) { score -= p5; sal1[4] += p5 } }
        if (b3==11) { if (b1==8 || b2==8) { score -= p5; sal1[4] += p5 } }

        if ((a1==1 && a2==4) || (a1==2 && a2==11) || (a1==3 && a2==6) || (a1==6 && a2==9) || (a1==8 && a2==11)) { score -= p5; sal0[4] += p5 }
        if ((a1==4 && a2==1) || (a1==11 && a2==2) || (a1==6 && a2==3) || (a1==9 && a2==6) || (a1==11 && a2==8)) { score -= p5; sal0[4] += p5 }
        if ((b1==1 && b2==4) || (b1==2 && b2==11) || (b1==3 && b2==6) || (b1==6 && b2==9) || (b1==8 && b2==11)) { score -= p5; sal1[4] += p5 }
        if ((b1==4 && b2==1) || (b1==11 && b2==2) || (b1==6 && b2==3) || (b1==9 && b2==6) || (b1==11 && b2==8)) { score -= p5; sal1[4] += p5 }

        // Rule 5
        if (a3==7) { if (a1==4 || a2==4) { score -= p6; sal0[5] += p6 } }
        if (a3==5) { if (a1==2 || a2==2) { score -= p6; sal0[5] += p6 } }
        if (a3==4) { if (a1==7 || a2==7) { score -= p6; sal0[5] += p6 } }
        if (a3==2) { if (a1==5 || a2==5) { score -= p6; sal0[5] += p6 } }
        if (b3==7) { if (b1==4 || b2==4) { score -= p6; sal1[5] += p6 } }
        if (b3==5) { if (b1==2 || b2==2) { score -= p6; sal1[5] += p6 } }
        if (b3==4) { if (b1==7 || b2==7) { score -= p6; sal1[5] += p6 } }
        if (b3==2) { if (b1==5 || b2==5) { score -= p6; sal1[5] += p6 } }
        if ((a1==7 && a2==4) || (a1==5 && a2==2) || (a1==4 && a2==7) || (a1==2 && a2==5)) { score -= p6; sal0[5] += p6 }
        val bRule5 = (b1==7 && b2==4) || (b1==5 && b2==2) || (b1==4 && b2==7) || (b1==2 && b2==5)
        if (bRule5) { score -= p6; sal1[5] += p6 }

        // Rule 6
        val aRule6 = (token0[4]==5 && a3==5) || (token0[4]==4 && a3==2) || (token0[4]==3 && a3==11) || (token0[4]==2 && a3==8) || (token0[4]==1 && a3==5) || (token0[4]==10 && a3==2) || (token0[4]==9 && a3==11)
        if (aRule6) { if (gender0==1) { score -= p7; sal0[6] += p7 } else { score -= p71; sal0[6] += p71 } }
        val bRule6 = (token1[4]==5 && b3==5) || (token1[4]==4 && b3==2) || (token1[4]==3 && b3==11) || (token1[4]==2 && b3==8) || (token1[4]==1 && b3==5) || (token1[4]==10 && b3==2) || (token1[4]==9 && b3==11)
        if (bRule6) { if (gender1==1) { score -= p7; sal1[6] += p7 } else { score -= p71; sal1[6] += p71 } }

        // Rule 7
        val aRule7_1 = (token0[4] == 9 && a3 == 5) || (token0[4] == 5 && a3 == 11) || (token0[4] == 7 && a3 == 5) || (token0[4] == 7 && a3 == 11)
        if (gender0 != 1 && aRule7_1) { score -= p81; sal0[7] += p81 }
        val aRule7_2 = (token0[2] == 9 && a2 == 5) || (token0[2] == 5 && a2 == 11) || (token0[2] == 7 && a2 == 5) || (token0[4] == 7 && a2 == 11)
        if (gender0 != 1 && aRule7_2) { score -= p82; sal0[7] += p82 }
        val aRule7_3 = (token0[0] == 9 && a1 == 5) || (token0[0] == 5 && a1 == 11) || (token0[0] == 7 && a1 == 5) || (token0[0] == 7 && a1 == 11)
        if (gender0 != 1 && aRule7_3) { score -= p83; sal0[7] += p83 }

        val bRule7_1 = (token1[4] == 9 && b3 == 5) || (token1[4] == 5 && b3 == 11) || (token1[4] == 7 && b3 == 5) || (token1[4] == 7 && b3 == 11)
        if (gender1 != 1 && bRule7_1) { score -= p81; sal1[7] += p81 }
        val bRule7_2 = (token1[2] == 9 && b2 == 5) || (token1[2] == 5 && b2 == 11) || (token1[2] == 7 && b2 == 5) || (token1[2] == 7 && b2 == 11)
        if (gender1 != 1 && bRule7_2) { score -= p82; sal1[7] += p82 }
        val bRule7_3 = (token1[0] == 9 && b1 == 5) || (token1[0] == 5 && b1 == 11) || (token1[0] == 7 && b1 == 5) || (token1[0] == 7 && b1 == 11)
        if (gender1 != 1 && bRule7_3) { score -= p83; sal1[7] += p83 }

        return Pair(score, listOf(sal0, sal1))
    }



    fun startAnalysis(
        year1: String, month1: String, day1: String, gender1str: String, nickname1: String,
        year2: String, month2: String, day2: String, gender2str: String, nickname2: String
    ) {
        viewModelScope.launch {
            try {
                val gender0 = if (gender1str == "1") 1 else 0
                val gender1 = if (gender2str == "1") 1 else 0

                // 1. API 호출 (일주 정보 획득)
                val response1 = kasiApi.getLunarDate(KASI_API_KEY, year1, month1, day1)
                val iljin1 = response1.body?.items?.item?.lunIljin

                val response2 = kasiApi.getLunarDate(KASI_API_KEY, year2, month2, day2)
                val iljin2 = response2.body?.items?.item?.lunIljin

                if (iljin1 == null || iljin2 == null) {
                    _errorEvent.postValue("API에서 일주 정보를 가져오지 못했습니다.")
                    return@launch
                }

                // 2. cal.csv 기반 달력 계산 (년, 월) -> [ys, yg, ms, mg]
                val cal1 = getCalendar(year1.toInt(), month1.toInt(), day1.toInt())
                val cal2 = getCalendar(year2.toInt(), month2.toInt(), day2.toInt())

                // 3. API 데이터 파싱 (일) -> [ds, dg]
                val (d1s, d1e) = parseDayGanji(iljin1)
                val (d2s, d2e) = parseDayGanji(iljin2)

                // 4. 데이터 결합: [년천, 년지, 월천, 월지, 일천, 일지]
                // cal1: [ys, yg, ms, mg]
                val person0 = listOf(cal1[0], cal1[1], cal1[2], cal1[3], d1s, d1e)
                val person1 = listOf(cal2[0], cal2[1], cal2[2], cal2[3], d2s, d2e)

                // 5. TFLite 추론
                val ys = calculateSky(person0[0], person1[0])
                val ms = calculateSky(person0[2], person1[2])
                val ds = calculateSky(person0[4], person1[4])
                val ye = calculateEarth(person0[1], person1[1])
                val me = calculateEarth(person0[3], person1[3])
                val de = calculateEarth(person0[5], person1[5])

                val orgScore = (0.6 * ys) + (4.5 * ds) + (1.0 * ye) + (1.5 * me) + (4.5 * de)

                // 6. 규칙 적용
                val (finalScore, salLists) = applySajuRules(person0, person1, gender0, gender1, orgScore.toFloat())
                val sal0 = salLists[0]
                val sal1 = salLists[1]

                // 7. 스트레스 점수 & 보정
                val rawStressScore = if (sal0.sum() > 0 && sal1.sum() > 0) {
                    0.5 * (106 - orgScore) + (orgScore - finalScore) * 1.8
                } else {
                    0.5 * (106 - orgScore) + (orgScore - finalScore)
                }

                val displayFinalScore = finalScore.toFloat().coerceIn(0f, 100f)
                val displayStressScore = rawStressScore.toFloat().coerceIn(0f, 100f)

                val sal0Keywords = getSalKeywords(sal0)
                val sal1Keywords = getSalKeywords(sal1)

                // 8. 저장 및 반환
                // 상세 결과 보기를 위해 orgScore, keywords도 모두 저장
                saveToHistory(
                    nickname1, nickname2,
                    displayFinalScore, displayStressScore,
                    orgScore.toFloat(),
                    sal0Keywords, sal1Keywords
                )

                _analysisResult.postValue(SajuResult(
                    displayFinalScore,
                    displayStressScore,
                    orgScore.toFloat(),
                    sal0Keywords,
                    sal1Keywords,
                    nickname1,
                    nickname2
                ))

            } catch (e: Exception) {
                e.printStackTrace()
                _errorEvent.postValue("분석 중 오류: ${e.message}")
            }
        }
    }

    private fun saveToHistory(
        n1: String, n2: String,
        score: Float, stress: Float,
        org: Float,
        k1: List<String>, k2: List<String>
    ) {
        val history = AnalysisHistory(
            requesterUid = auth.currentUser?.uid ?: "unknown",
            requesterNickname = n1,
            targetNickname = n2,
            finalScore = score,
            stressScore = stress,
            orgScore = org,
            sal0Keywords = k1,
            sal1Keywords = k2
        )
        db.collection("AnalysisHistory").add(history)
    }
}