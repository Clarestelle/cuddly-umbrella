package com.github.kr328.clash

import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.github.kr328.clash.core.bridge.Bridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 自動抓取節點畫面：搜尋引擎 + TG 頻道抓取 → 測速 → 生成 Profile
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
            status.text = "抓取中…搜尋引擎輪換 + TG 頻道 + 測速，約 1-3 分鐘"
            lifecycleScope.launch {
                val yaml = withContext(Dispatchers.IO) {
                    Bridge.nativeCrawlNodes(180)
                }
                progress.visibility = ProgressBar.GONE
                button.isEnabled = true
                if (yaml.isEmpty()) {
                    status.text = "這次沒抓到可用節點，稍後再試 🌸"
                } else {
                    val file = File(filesDir, "crawled-profile.yaml")
                    file.writeText(yaml)
                    status.text = "抓取完成 ✅ 已存為 Profile：${file.name}"
                }
            }
        }
    }
}
