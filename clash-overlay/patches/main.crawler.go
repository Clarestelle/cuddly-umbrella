// 加到 core/src/main/golang/native/main.go
// 需要 import "cfa/native/crawlerbridge" 與 "time"

//export crawlNodes
func crawlNodes(timeoutSeconds C.int) C.c_string {
	yaml, alive, err := crawlerbridge.CrawlNodes(
		time.Duration(timeoutSeconds) * time.Second)
	if err != nil || alive == 0 {
		return C.CString("")
	}
	return C.CString(yaml)
}
