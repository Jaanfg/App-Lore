package com.javierrfg.lore.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class OpenLibrarySearchResponse(
    @SerializedName("numFound")
    val totalEncontrados: Int = 0,
    @SerializedName("docs")
    val documentos: List<OpenLibraryDoc> = emptyList()
)

data class OpenLibraryDoc(
    @SerializedName("key")
    val key: String? = null,
    @SerializedName("title")
    val title: String? = null,
    @SerializedName("author_name")
    val authorName: List<String>? = null,
    @SerializedName("first_publish_year")
    val firstPublishYear: Int? = null,
    @SerializedName("cover_i")
    val coverId: Int? = null,
    @SerializedName("ebook_access")
    val ebookAccess: String? = null,
    @SerializedName("ia")
    val ia: List<String>? = null
)

interface OpenLibraryApi {
    @GET("search.json")
    suspend fun buscarLibros(
        @Query("q") consulta: String,
        @Query("limit") limite: Int = 15,
        @Query("fields") campos: String = "key,title,author_name,first_publish_year,cover_i,ebook_access,ia",
        @Query("mode") modo: String? = null
    ): OpenLibrarySearchResponse
}

object OpenLibraryClient {
    private const val BASE_URL = "https://openlibrary.org/"

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val peticion = chain.request().newBuilder()
                    .header("User-Agent", "LoreAndroidApp/1.0 (com.javierrfg.lore)")
                    .build()
                chain.proceed(peticion)
            }
            .addInterceptor(logging)
            .build()
    }

    val api: OpenLibraryApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenLibraryApi::class.java)
    }
}