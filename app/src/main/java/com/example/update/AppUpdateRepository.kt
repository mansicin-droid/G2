package com.example.update

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

sealed class UpdateCheckResult {
    data object Idle : UpdateCheckResult()
    data object Checking : UpdateCheckResult()
    data object Offline : UpdateCheckResult()
    data object UpToDate : UpdateCheckResult()
    data class UpdateAvailable(
        val versionTag: String,
        val releaseNotes: String,
        val apkAssetName: String?,
        val apkSizeBytes: Long,
        val targetUrl: String,
        val releasePageUrl: String = targetUrl
    ) : UpdateCheckResult()
    data object Error : UpdateCheckResult()
}

class AppUpdateRepository(private val context: Context) {

    private val api: GitHubReleasesApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubReleasesApi::class.java)
    }

    fun isNetworkAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun checkLatestRelease(): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext UpdateCheckResult.Offline
        }

        return@withContext try {
            val release = api.getLatestRelease()
            if (release.draft || release.tagName.isBlank()) {
                UpdateCheckResult.UpToDate
            } else if (!SemVerCompare.isNewerVersion(release.tagName, BuildConfig.VERSION_NAME)) {
                UpdateCheckResult.UpToDate
            } else {
                val apkAsset = release.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true) && isTrustedGitHubUrl(it.browserDownloadUrl)
                }
                val fallbackReleasePage = if (isTrustedGitHubUrl(release.htmlUrl)) {
                    release.htmlUrl
                } else {
                    "https://github.com/mansicin-droid/G/releases/latest"
                }
                val safeUrl = apkAsset?.browserDownloadUrl ?: fallbackReleasePage
                UpdateCheckResult.UpdateAvailable(
                    versionTag = release.tagName,
                    releaseNotes = release.body.ifBlank { "Yeni özellikler ve iyileştirmeler hazır!" },
                    apkAssetName = apkAsset?.name,
                    apkSizeBytes = apkAsset?.size ?: 0L,
                    targetUrl = safeUrl,
                    releasePageUrl = fallbackReleasePage
                )
            }
        } catch (_: Throwable) {
            if (!isNetworkAvailable()) UpdateCheckResult.Offline else UpdateCheckResult.Error
        }
    }

    private fun isTrustedGitHubUrl(url: String): Boolean {
        return url.startsWith("https://github.com/mansicin-droid/G/") ||
            url.startsWith("https://objects.githubusercontent.com/")
    }
}
