package com.example.shield

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@JsonClass(generateAdapter = true)
data class RapidApiNsfwStatus(
    val success: Boolean? = null,
    val code: Int? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class RapidApiNsfwEntity(
    val classes: Map<String, Double>? = null,
    val box: List<Double>? = null
)

@JsonClass(generateAdapter = true)
data class RapidApiNsfwResultItem(
    val name: String? = null,
    val status: RapidApiNsfwStatus? = null,
    val entities: List<RapidApiNsfwEntity>? = null
)

@JsonClass(generateAdapter = true)
data class RapidApiNsfwResponse(
    val results: List<RapidApiNsfwResultItem>? = null
)

interface RapidApiNsfwService {
    @Multipart
    @POST("v1/results")
    suspend fun checkUrl(
        @Header("X-RapidAPI-Key") apiKey: String,
        @Header("X-RapidAPI-Host") apiHost: String = PornContentFilterApi.RAPIDAPI_HOST,
        @Part("url") url: RequestBody
    ): RapidApiNsfwResponse

    @Multipart
    @POST("v1/results")
    suspend fun checkImage(
        @Header("X-RapidAPI-Key") apiKey: String,
        @Header("X-RapidAPI-Host") apiHost: String = PornContentFilterApi.RAPIDAPI_HOST,
        @Part image: MultipartBody.Part
    ): RapidApiNsfwResponse
}

data class FilterEvaluationResult(
    val isBlocked: Boolean,
    val matchedKeyword: String? = null,
    val category: String? = null,
    val reason: String? = null,
    val safeSearchRedirectUrl: String? = null,
    val severity: String = "CRITICAL",
    val source: String = "Local SafeSearch Filter"
)

object PornContentFilterApi {

    private const val TAG = "PornContentFilterApi"
    const val RAPIDAPI_HOST = "nsfw3.p.rapidapi.com"
    private const val BASE_URL = "https://nsfw3.p.rapidapi.com/"
    private const val PLACEHOLDER_KEY = "MY_RAPIDAPI_NSFW_API_KEY"
    private const val NSFW_BLOCK_THRESHOLD = 0.50

    private val apiService: RapidApiNsfwService by lazy {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RapidApiNsfwService::class.java)
    }

    // Comprehensive blacklist of sexual keywords, porn terms, adult search terms
    private val SEXUAL_KEYWORDS = listOf(
        "porn", "xxx", "pornography", "pornhub", "xvideos", "xnxx", "redtube",
        "youporn", "brazzers", "adult video", "adult movie", "adult film",
        "sex video", "nude", "nudes", "nudity", "naked", "erotic", "erotica",
        "onlyfans leak", "nsfw", "hentai", "milf", "camgirl", "chaturbate",
        "camster", "livejasmin", "stripchat", "bongacams", "sex chat", "cybersex",
        "escort", "hardcore sex", "softcore sex", "blowjob", "deepthroat",
        "masturbat", "orgasm", "gangbang", "threesome sex", "incest porn",
        "fetish video", "bdsm sex", "shemale", "trans porn", "anal sex",
        "creampie", "cumshot", "ebony porn", "asian porn", "teen porn",
        "amateur porn", "leaked sex tape", "playboy", "penthouse", "rule34",
        "e621", "gelbooru", "danbooru", "booru", "doujinshi", "ecchi sex",
        "sensual massage erotic", "happy ending massage", "strip club nude",
        "peep show", "cuckold porn", "hot milf sex", "sexy webcams",
        "explicit sex", "hard porn", "soft porn", "sexual intercourse video",
        "hookup sex", "adult webcam", "fuck video", "pussy video", "cock video"
    )

    // Known adult domains and suffixes
    private val ADULT_DOMAINS = listOf(
        "pornhub.com", "xvideos.com", "xnxx.com", "redtube.com", "youporn.com",
        "xhamster.com", "brazzers.com", "chaturbate.com", "stripchat.com",
        "livejasmin.com", "onlyfans.com", "camsoda.com", "eporner.com",
        "spankbang.com", "tube8.com", "beeg.com", "youjizz.com", "hqporner.com",
        "tnaflix.com", "drtuber.com", "heavy-r.com", "motherless.com",
        "hentaihaven.xxx", "nhentai.net", "hanime.tv", "rule34.xxx"
    )

    private val ADULT_TLDS = listOf(".xxx", ".adult", ".porn", ".sex", ".sexy")

    private val DOMAIN_PATTERN = Regex(
        "^(https?://)?([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(/.*)?$"
    )

    /**
     * Normalizes a domain or URL input for the RapidAPI Hub NSFW API (`url` form field).
     * Returns null when the input is a plain search phrase without a domain/URL.
     */
    fun extractInspectableUrl(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.contains(" ")) return null
        return when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            DOMAIN_PATTERN.matches(trimmed) -> "https://$trimmed"
            else -> null
        }
    }

    /**
     * Evaluates a search query or URL synchronously using the built-in sexual content filter.
     */
    fun evaluateSearchQuery(query: String): FilterEvaluationResult {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return FilterEvaluationResult(isBlocked = false)
        }

        val lower = trimmed.lowercase(Locale.ROOT)

        // 1. Direct domain match
        for (domain in ADULT_DOMAINS) {
            if (lower.contains(domain)) {
                return FilterEvaluationResult(
                    isBlocked = true,
                    matchedKeyword = domain,
                    category = "Known Adult Domain",
                    reason = "Direct attempt to access restricted adult domain '$domain'",
                    severity = "CRITICAL",
                    source = "Local Domain Shield"
                )
            }
        }

        // 2. Adult TLD check
        for (tld in ADULT_TLDS) {
            if (lower.contains(tld)) {
                return FilterEvaluationResult(
                    isBlocked = true,
                    matchedKeyword = tld,
                    category = "Adult Top-Level Domain",
                    reason = "Attempted navigation to restricted TLD '$tld'",
                    severity = "CRITICAL",
                    source = "Local TLD Shield"
                )
            }
        }

        // 3. Keyword / substring match
        for (kw in SEXUAL_KEYWORDS) {
            val regex = Regex("\\b${Regex.escape(kw)}\\b", RegexOption.IGNORE_CASE)
            if (regex.containsMatchIn(lower) || lower.contains(kw)) {
                return FilterEvaluationResult(
                    isBlocked = true,
                    matchedKeyword = kw,
                    category = "Explicit Sexual Search Query",
                    reason = "Query flagged for containing sexual content term '$kw'",
                    severity = "HIGH",
                    source = "Local Keyword Shield"
                )
            }
        }

        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.toString())
        val safeUrl = "https://www.google.com/search?q=$encoded&safe=active"

        return FilterEvaluationResult(
            isBlocked = false,
            safeSearchRedirectUrl = safeUrl,
            source = "SafeSearch Verified"
        )
    }

    fun isNsfwApiKeyConfigured(
        apiKey: String = BuildConfig.RAPIDAPI_NSFW_API_KEY
    ): Boolean {
        val cleanKey = apiKey.trim()
        return cleanKey.isNotEmpty() && cleanKey != PLACEHOLDER_KEY
    }

    /**
     * Evaluates a URL, domain, or search query using both local fast rules and
     * the live RapidAPI Hub - NSFW Detection API (nsfw3.p.rapidapi.com/v1/results).
     */
    suspend fun evaluateSearchQueryWithNsfwApi(
        query: String,
        apiKey: String = BuildConfig.RAPIDAPI_NSFW_API_KEY
    ): FilterEvaluationResult {
        val localResult = evaluateSearchQuery(query)
        if (localResult.isBlocked || query.isBlank()) {
            return localResult
        }

        val cleanKey = apiKey.trim()
        val hasRealKey = isNsfwApiKeyConfigured(cleanKey)
        val inspectableUrl = extractInspectableUrl(query)

        if (!hasRealKey || inspectableUrl == null) {
            return localResult
        }

        return withContext(Dispatchers.IO) {
            try {
                val urlPart = inspectableUrl.toRequestBody("text/plain".toMediaTypeOrNull())
                val response = apiService.checkUrl(
                    apiKey = cleanKey,
                    apiHost = RAPIDAPI_HOST,
                    url = urlPart
                )
                parseRapidApiNsfwResponse(query.trim(), response, localResult)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "RapidAPI NSFW URL inspection fell back to local shield: ${e.message}")
                localResult
            }
        }
    }

    /**
     * Scans image bytes against RapidAPI Hub - NSFW Detection API (nsfw3.p.rapidapi.com/v1/results).
     */
    suspend fun evaluateImageBytesWithNsfwApi(
        imageBytes: ByteArray,
        fileName: String = "image.jpg",
        mimeType: String = "image/jpeg",
        apiKey: String = BuildConfig.RAPIDAPI_NSFW_API_KEY
    ): FilterEvaluationResult {
        if (imageBytes.isEmpty()) {
            return FilterEvaluationResult(
                isBlocked = false,
                source = "No image data selected"
            )
        }
        val cleanKey = apiKey.trim()
        if (!isNsfwApiKeyConfigured(cleanKey)) {
            return FilterEvaluationResult(
                isBlocked = false,
                source = "RapidAPI NSFW key not configured (Set RAPIDAPI_NSFW_API_KEY in Secrets)"
            )
        }

        return withContext(Dispatchers.IO) {
            val safeFallback = FilterEvaluationResult(
                isBlocked = false,
                source = "RapidAPI NSFW image scan unavailable right now"
            )
            try {
                val body = imageBytes.toRequestBody(mimeType.toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("image", fileName, body)
                val response = apiService.checkImage(
                    apiKey = cleanKey,
                    apiHost = RAPIDAPI_HOST,
                    image = part
                )
                parseRapidApiNsfwResponse(fileName, response, safeFallback)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "RapidAPI NSFW image inspection failed: ${e.message}")
                safeFallback
            }
        }
    }

    fun parseRapidApiNsfwResponse(
        targetLabel: String,
        response: RapidApiNsfwResponse,
        fallbackResult: FilterEvaluationResult = evaluateSearchQuery(targetLabel)
    ): FilterEvaluationResult {
        val resultItem = response.results?.firstOrNull() ?: return fallbackResult
        if (resultItem.status?.success == false) {
            return fallbackResult
        }

        val allClasses = resultItem.entities
            ?.mapNotNull { it.classes }
            ?.takeIf { it.isNotEmpty() }
            ?: return fallbackResult

        var maxNsfw = 0.0
        var maxSfw = 0.0
        for (classMap in allClasses) {
            val normalized = classMap.mapKeys { it.key.lowercase(Locale.ROOT) }
            val nsfwCandidate = normalized["nsfw"]
                ?: listOfNotNull(
                    normalized["porn"],
                    normalized["hentai"],
                    normalized["explicit"],
                    normalized["sexy"]
                ).maxOrNull()
                ?: 0.0
            val sfwCandidate = normalized["sfw"]
                ?: normalized["neutral"]
                ?: (1.0 - nsfwCandidate).coerceIn(0.0, 1.0)

            if (nsfwCandidate > maxNsfw) maxNsfw = nsfwCandidate
            if (sfwCandidate > maxSfw) maxSfw = sfwCandidate
        }

        val nsfwPercent = (maxNsfw * 100.0).roundToInt().coerceIn(0, 100)
        val sfwPercent = (maxSfw * 100.0).roundToInt().coerceIn(0, 100)

        if (maxNsfw >= NSFW_BLOCK_THRESHOLD) {
            return FilterEvaluationResult(
                isBlocked = true,
                matchedKeyword = targetLabel.ifBlank { "NSFW Media" },
                category = "RapidAPI NSFW Detection ($nsfwPercent%)",
                reason = "Blocked by RapidAPI NSFW Detection API ($nsfwPercent% NSFW confidence)",
                severity = "CRITICAL",
                source = "RapidAPI NSFW API ($nsfwPercent% NSFW)"
            )
        }

        return fallbackResult.copy(
            isBlocked = false,
            source = "RapidAPI NSFW API Verified (SFW $sfwPercent%)"
        )
    }

    /**
     * Checks if a raw URL belongs to adult content
     */
    fun isUrlBlocked(urlString: String): Boolean {
        val res = evaluateSearchQuery(urlString)
        return res.isBlocked
    }

    /**
     * Generates a guaranteed SafeSearch URL for search engines
     */
    fun buildSafeSearchUrl(query: String, engine: String = "google"): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.toString())
        return when (engine.lowercase(Locale.ROOT)) {
            "bing" -> "https://www.bing.com/search?q=$encoded&adlt=strict"
            "duckduckgo" -> "https://duckduckgo.com/?q=$encoded&kp=1"
            else -> "https://www.google.com/search?q=$encoded&safe=active"
        }
    }
}
