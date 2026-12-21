#!/bin/bash
# 把抓取核心完整套用到 ClashMetaForAndroid：Go 套件 + JNI + Kotlin 畫面
set -e
CMFA="$1"
if [ -z "$CMFA" ]; then echo "用法: $0 <ClashMetaForAndroid路徑>"; exit 1; fi
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

# 1. Go 抓取套件 + 橋接
mkdir -p "$CMFA/core/src/main/golang/crawler"
cp "$ROOT"/crawler/*.go "$CMFA/core/src/main/golang/crawler/"
cp -r "$ROOT/clash-overlay/core/src/main/golang/native/crawlerbridge" \
  "$CMFA/core/src/main/golang/native/"

# 2. Go JNI 匯出 crawlNodes（加到 native/main.go）
python3 - "$CMFA" <<'PYEOF'
import sys, pathlib
cmfa = pathlib.Path(sys.argv[1])
main_go = cmfa/"core/src/main/golang/native/main.go"
text = main_go.read_text()
if "crawlNodes" not in text:
    text = text.replace('"runtime/debug"',
        '"runtime/debug"\n\t"fmt"\n\t"time"\n\n\t"cfa/native/crawlerbridge"', 1)
    text += '''
//export crawlNodes
func crawlNodes(timeoutSeconds C.int) C.c_string {
	yaml, alive, err := crawlerbridge.CrawlNodes(
		time.Duration(timeoutSeconds) * time.Second)
	if err != nil {
		return C.CString("ERR:" + err.Error())
	}
	return C.CString(fmt.Sprintf("%d\n%s", alive, yaml))
}
'''
    main_go.write_text(text)

# 3. C JNI 橋接（加到 core/src/main/cpp/main.c）
main_c = cmfa/"core/src/main/cpp/main.c"
text = main_c.read_text()
if "nativeCrawlNodes" not in text:
    text += '''
JNIEXPORT jstring JNICALL
Java_com_github_kr328_clash_core_bridge_Bridge_nativeCrawlNodes(JNIEnv *env, jobject thiz,
                                                                jint timeout_seconds) {
    TRACE_METHOD();

    scoped_string response = crawlNodes(timeout_seconds);

    return new_string(response);
}
'''
    main_c.write_text(text)

# 4. Kotlin Bridge 宣告
bridge = cmfa/"core/src/main/java/com/github/kr328/clash/core/bridge/Bridge.kt"
text = bridge.read_text()
if "nativeCrawlNodes" not in text:
    text = text.replace("external fun nativeReset()",
        "external fun nativeReset()\n    external fun nativeCrawlNodes(timeoutSeconds: Int): String", 1)
    bridge.write_text(text)
print("patches applied")
PYEOF

# 5. Kotlin 抓取畫面
cp "$ROOT/clash-overlay/patches/CrawlerActivity.kt" \
  "$CMFA/app/src/main/java/com/github/kr328/clash/CrawlerActivity.kt"

echo "✅ 抓取核心完整套用（Go+JNI+Kotlin畫面）"

# 6. AndroidManifest 註冊抓取畫面（桌面第二個入口）
python3 - "$CMFA" <<'PYEOF'
import sys, pathlib
manifest = pathlib.Path(sys.argv[1])/"app/src/main/AndroidManifest.xml"
text = manifest.read_text()
if "CrawlerActivity" not in text:
    entry = '''
        <activity
            android:name=".CrawlerActivity"
            android:exported="true"
            android:label="自動抓取節點">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
'''
    text = text.replace("</application>", entry + "    </application>", 1)
    manifest.write_text(text)
print("manifest patched")
PYEOF
