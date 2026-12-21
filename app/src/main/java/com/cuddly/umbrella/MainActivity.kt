package com.cuddly.umbrella

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * 可愛的雨傘：輸入 GitHub repo → 下載 zip 分析 → 生成 workflow
 * → 觸發 GitHub Actions 建置 → 下載 APK 安裝
 */
class MainActivity : AppCompatActivity() {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("umbrella", MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(48, 48, 48, 48)
        }
        val repoInput = EditText(this).apply {
            hint = "GitHub repo，如 Clarestelle/DroidPy-2.0 或完整網址"
            setText(prefs.getString("repo", ""))
        }
        val tokenInput = EditText(this).apply {
            hint = "GitHub Token（需要 repo + workflow 權限）"
            setText(prefs.getString("token", ""))
        }
        val status = TextView(this).apply { text = "輸入 repo 後按建置 🌸" }
        val progress = ProgressBar(this).apply { visibility = ProgressBar.GONE }
        val button = Button(this).apply { text = "☂️ 下載並建置 APK" }
        layout.addView(repoInput); layout.addView(tokenInput)
        layout.addView(button); layout.addView(progress); layout.addView(status)
        setContentView(ScrollView(this).apply { addView(layout) })

        button.setOnClickListener {
            val repo = repoInput.text.toString().trim()
                .removePrefix("https://github.com/").removeSuffix(".git").trim('/')
            val token = tokenInput.text.toString().trim()
            if (repo.count { it == '/' } != 1 || token.isEmpty()) {
                status.text = "repo 格式要 owner/name，Token 不能空 🌸"; return@setOnClickListener
            }
            prefs.edit().putString("repo", repo).putString("token", token).apply()
            button.isEnabled = false; progress.visibility = ProgressBar.VISIBLE
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    status.text = "下載 zip 分析專案中…"
                    val type = withContext(Dispatchers.IO) { analyzeZip(repo, token) }
                    status.text = "專案類型：$type，生成 workflow 觸發建置…"
                    val runId = withContext(Dispatchers.IO) { triggerBuild(repo, token, type) }
                    status.text = "建置中…run #$runId（約 5-10 分鐘）"
                    val apk = withContext(Dispatchers.IO) { waitAndDownload(repo, token, runId) }
                    status.text = "建置完成 ✅ 準備安裝"
                    installApk(apk)
                } catch (e: Exception) {
                    status.text = "出錯了：${e.message}"
                } finally {
                    progress.visibility = ProgressBar.GONE; button.isEnabled = true
                }
            }
        }
    }

    private fun request(url: String, token: String): Request.Builder =
        Request.Builder().url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")

    /** 下載 zip，分析專案類型 */
    private fun analyzeZip(repo: String, token: String): String {
        val url = "https://api.github.com/repos/$repo/zipball"
        client.newCall(request(url, token).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw Exception("下載 zip 失敗 HTTP ${resp.code}")
            val names = mutableListOf<String>()
            ZipInputStream(resp.body!!.byteStream()).use { zip ->
                var e = zip.nextEntry
                while (e != null && names.size < 500) { names.add(e.name); e = zip.nextEntry }
            }
            return when {
                names.any { it.endsWith("pubspec.yaml") } -> "flutter"
                names.any { it.endsWith("build.gradle.kts") || it.endsWith("build.gradle") } -> "gradle"
                else -> throw Exception("看不出專案類型（需要 Gradle 或 Flutter 專案）")
            }
        }
    }

    /** 生成 workflow 寫入 repo 並觸發 */
    private fun triggerBuild(repo: String, token: String, type: String): Long {
        val workflow = if (type == "flutter") FLUTTER_WORKFLOW else GRADLE_WORKFLOW
        val path = ".github/workflows/umbrella-build.yml"
        // 查現有檔案 sha（更新用）
        var sha: String? = null
        client.newCall(request("https://api.github.com/repos/$repo/contents/$path", token).build())
            .execute().use { if (it.isSuccessful) sha = JSONObject(it.body!!.string()).optString("sha") }
        val body = JSONObject().apply {
            put("message", "ci: umbrella build workflow")
            put("content", Base64.getEncoder().encodeToString(workflow.toByteArray()))
            if (!sha.isNullOrEmpty()) put("sha", sha)
        }
        client.newCall(
            request("https://api.github.com/repos/$repo/contents/$path", token)
                .put(body.toString().toRequestBody("application/json".toMediaType())).build()
        ).execute().use { if (!it.isSuccessful) throw Exception("寫入 workflow 失敗 HTTP ${it.code}（Token 需要 workflow 權限）") }
        // 觸發 workflow_dispatch
        Thread.sleep(3000)
        client.newCall(
            request("https://api.github.com/repos/$repo/actions/workflows/umbrella-build.yml/dispatches", token)
                .post(JSONObject().put("ref", "main").toString()
                    .toRequestBody("application/json".toMediaType())).build()
        ).execute().use { if (!it.isSuccessful) throw Exception("觸發建置失敗 HTTP ${it.code}") }
        Thread.sleep(5000)
        client.newCall(request("https://api.github.com/repos/$repo/actions/runs?per_page=1", token).build())
            .execute().use {
                val runs = JSONObject(it.body!!.string()).getJSONArray("workflow_runs")
                if (runs.length() == 0) throw Exception("找不到建置 run")
                return runs.getJSONObject(0).getLong("id")
            }
    }

    /** 等建置完成，下載 artifact 裡的 APK */
    private fun waitAndDownload(repo: String, token: String, runId: Long): File {
        repeat(120) {
            Thread.sleep(15000)
            client.newCall(request("https://api.github.com/repos/$repo/actions/runs/$runId", token).build())
                .execute().use {
                    val json = JSONObject(it.body!!.string())
                    if (json.getString("status") == "completed") {
                        if (json.getString("conclusion") != "success")
                            throw Exception("建置失敗，去 Actions 看日誌")
                        return downloadApk(repo, token, runId)
                    }
                }
        }
        throw Exception("建置逾時")
    }

    private fun downloadApk(repo: String, token: String, runId: Long): File {
        var artifactUrl: String? = null
        client.newCall(request("https://api.github.com/repos/$repo/actions/runs/$runId/artifacts", token).build())
            .execute().use {
                val arr = JSONObject(it.body!!.string()).getJSONArray("artifacts")
                if (arr.length() == 0) throw Exception("沒有 artifact")
                artifactUrl = arr.getJSONObject(0).getString("archive_download_url")
            }
        val apkFile = File(cacheDir, "umbrella.apk")
        client.newCall(request(artifactUrl!!, token).build()).execute().use { resp ->
            ZipInputStream(resp.body!!.byteStream()).use { zip ->
                var e = zip.nextEntry
                while (e != null) {
                    if (e.name.endsWith(".apk")) { apkFile.outputStream().use { zip.copyTo(it) }; return apkFile }
                    e = zip.nextEntry
                }
            }
        }
        throw Exception("artifact 裡沒有 APK")
    }

    private fun installApk(apk: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", apk)
        startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    companion object {
        const val GRADLE_WORKFLOW = """
name: Umbrella Build
on: [workflow_dispatch]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '17' }
      - uses: gradle/actions/setup-gradle@v4
      - run: gradle assembleDebug || ./gradlew assembleDebug
      - uses: actions/upload-artifact@v4
        with:
          name: umbrella-apk
          path: '**/*.apk'
"""
        const val FLUTTER_WORKFLOW = """
name: Umbrella Build
on: [workflow_dispatch]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: subosito/flutter-action@v2
      - run: flutter build apk --debug
      - uses: actions/upload-artifact@v4
        with:
          name: umbrella-apk
          path: build/app/outputs/flutter-apk/*.apk
"""
    }
}
