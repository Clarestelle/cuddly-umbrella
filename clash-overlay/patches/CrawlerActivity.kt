package com.github.kr328.clash

import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.github.kr328.clash.core.bridge.Bridge
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.util.withProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 自動抓取節點畫面：搜尋引擎 + TG 頻道抓取 → 測速 → 建立並啟用 Clash Profile
 */
class CrawlerActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        val status = TextView(this).apply { text = "按下方按鈕開始自動抓取節點 🌸" }
        val progress = ProgressBar(this).apply { visibility = ProgressBar.GONE }
        val button = Button(this).apply { text = "🕸️ 自動抓取節點" }
        layout.addView(status); layout.addView(progress); layout.addView(button)
        setContentView(layout)

        button.setOnClickListener {
            button.isEnabled = false
            progress.visibility = ProgressBar.VISIBLE
            status.text = "抓取中…TG 頻道 + 搜尋引擎輪換 + 測速，深層抓取約 3-8 分鐘"
            lifecycleScope.launch {
                try {
                    val yaml = withContext(Dispatchers.IO) {
                        Bridge.nativeCrawlNodes(600)
                    }
                    val count = yaml.substringBefore("\n").toIntOrNull() ?: 0
                    val body = yaml.substringAfter("\n", "")
                    if (count == 0 || body.isEmpty()) {
                        status.text = "抓取結果 0 個節點（回傳：${yaml.take(80)}）"
                    } else {
                        // 註冊成 Clash Profile 並啟用
                        withProfile {
                            val uuid = create(Profile.Type.File, "自動抓取節點")
                            val config = File(filesDir, "pending/$uuid/config.yaml")
                            config.parentFile?.mkdirs()
                            config.writeText(body)
                            commit(uuid)
                            queryByUUID(uuid)?.let { setActive(it) }
                        }
                        status.text = "抓取完成 ✅ $count 個節點，已建立並啟用 Profile"
                    }
                } catch (e: Exception) {
                    status.text = "出錯了：${e.message}"
                } finally {
                    progress.visibility = ProgressBar.GONE
                    button.isEnabled = true
                }
            }
        }
    }
}
