# Free Voice Studio（Android 原始碼）

這是一個可在 Android Studio 開啟的最小可用專案。它使用 Android 系統的 TextToSpeech 引擎，在手機本機執行語音合成，不連接 CoeFont、不含廣告、不設本 App 的每日字數額度。

## 重要限制
- 這不是 CoeFont 的破解版本，也不包含 CoeFont 專屬聲優／角色模型。
- 可選聲音由 Redmi K90 上已安裝的 Android TTS 引擎與語音資料決定。
- 若要離線使用，請在手機「設定 → 其他設定／語言與輸入法 → 文字轉語音輸出」中選擇引擎並下載離線語音資料（不同 HyperOS 版本路徑可能不同）。
- Android TTS 引擎的語音品質、語言與是否離線，取決於實際安裝的引擎／語音包。
- 匯出時由系統建立 WAV 文件位置，合成完成後寫入該位置。

## 建置
1. 電腦安裝 Android Studio（建議近期穩定版）及 Android SDK 35。
2. 解壓 ZIP，Android Studio 選擇 Open，開啟 `FreeVoiceStudio` 資料夾。
3. 等待 Gradle Sync 完成。
4. 連接 Redmi K90，開啟開發人員選項與 USB 偵錯。
5. 按 Run 安裝到手機。

## 使用
1. 選擇繁體中文、簡體中文、日文或英文。
2. 在「手機已安裝的語音」選擇聲音。
3. 輸入文字，調整語速與音調。
4. 按「朗讀」試聽，或按「匯出音檔（WAV）」保存。

## 隱私
此專案本身沒有網路權限、不收集文字、不上傳音訊。若手機所選 TTS 語音標示「需網路」，則語音引擎本身可能連線處理。


## 雲端自動編譯 APK（不需本機安裝 Android SDK）
此專案包含 `.github/workflows/build-apk.yml`。將整個資料夾上傳到自己的 GitHub repository，進入 **Actions → Build Android APK → Run workflow**。成功後在該次工作流程頁面的 Artifacts 下載 `FreeVoiceStudio-debug-apk`，解壓即可取得 `app-debug.apk`。這是 debug 簽章 APK，適合個人測試；正式發布需自行設定簽章。
