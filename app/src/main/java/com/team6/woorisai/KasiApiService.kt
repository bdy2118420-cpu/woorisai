package com.team6.woorisai

import org.simpleframework.xml.Element
import org.simpleframework.xml.Root
import retrofit2.http.GET
import retrofit2.http.Query

// Retrofit이 API 호출을 처리할 인터페이스
interface KasiApiService {

    @GET("B090041/openapi/service/LrsrCldInfoService/getLunCalInfo")
    suspend fun getLunarDate(
        @Query("ServiceKey") serviceKey: String,
        @Query("solYear") year: String,
        @Query("solMonth") month: String,
        @Query("solDay") day: String
    ): KasiApiResponse
}

// --- API XML 응답을 매핑할 데이터 클래스 ---

@Root(name = "response", strict = false)
data class KasiApiResponse(
    @field:Element(name = "body")
    var body: Body? = null
)

@Root(name = "body", strict = false)
data class Body(
    @field:Element(name = "items")
    var items: Items? = null
)

@Root(name = "items", strict = false)
data class Items(
    @field:Element(name = "item")
    var item: Item? = null
)

// 🔴 [수정됨]
@Root(name = "item", strict = false)
data class Item(
    // (korean)일주 정보 (예: "갑자")
    // 'ganji' -> 'lunIljin'으로 수정
    @field:Element(name = "lunIljin", required = false)
    var lunIljin: String? = null
)