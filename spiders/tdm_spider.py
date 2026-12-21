# -*- coding: utf-8 -*-
"""
澳門 TDM（粵語） 點播爬蟲
適用：FongMi TV / CatVodSpider Python 規範
所需第三方庫：requests（FongMi 內建環境通常已含）
"""
import re
import requests

try:
    from base.spider import Spider as BaseSpider
except ImportError:
    class BaseSpider:  # 本地測試用替身
        pass


class Spider(BaseSpider):
    """澳門 TDM（粵語）"""

    host = "https://www.tdm.com.mo"
    headers = {
        "User-Agent": "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36",
        "Referer": "https://www.tdm.com.mo/",
    }

    def getName(self):
        return "澳門 TDM（粵語）"

    def init(self, extend=""):
        pass

    def homeContent(self, filter):
        """首頁分類：港台電視31 / 32 / 粵語節目"""
        classes = [
            {"type_id": "tv31", "type_name": "港台電視31"},
            {"type_id": "tv32", "type_name": "港台電視32"},
            {"type_id": "cantonese", "type_name": "粵語節目"},
        ]
        return {"class": classes, "list": []}

    def categoryContent(self, tid, pg, filter, extend):
        """分類列表：抓取 澳門 TDM（粵語） 節目頁連結（網站改版時調整 regex）"""
        videos = []
        try:
            resp = requests.get(
                f"{self.host}/tv", headers=self.headers, timeout=10
            )
            resp.encoding = "utf-8"
            for href, title in re.findall(
                r'href="(/tv/[^"]+)"[^>]*>([^<]{2,60})<', resp.text
            ):
                videos.append({
                    "vod_id": href,
                    "vod_name": title.strip(),
                    "vod_pic": "",
                    "vod_remarks": "粵語",
                })
        except Exception:
            pass
        return {"list": videos, "page": pg, "pagecount": 1,
                "limit": len(videos), "total": len(videos)}

    def detailContent(self, ids):
        """詳情：解析節目頁 m3u8 播放地址"""
        vod_id = ids[0]
        play_url = ""
        try:
            resp = requests.get(
                self.host + vod_id, headers=self.headers, timeout=10
            )
            match = re.search(r'https?://[^"\']+\.m3u8[^"\']*', resp.text)
            if match:
                play_url = match.group(0)
        except Exception:
            pass
        return {"list": [{
            "vod_id": vod_id,
            "vod_name": "澳門 TDM（粵語） 節目",
            "vod_play_from": "澳門 TDM（粵語）",
            "vod_play_url": f"播放${play_url}" if play_url else "",
        }]}

    def searchContent(self, key, quick, pg="1"):
        """搜尋：以關鍵字過濾分類列表"""
        result = self.categoryContent("cantonese", pg, False, {})
        result["list"] = [
            v for v in result["list"] if key in v["vod_name"]
        ]
        return result

    def playerContent(self, flag, id, vipFlags):
        """播放：直接回傳 m3u8"""
        return {"parse": 0, "url": id, "header": self.headers}
