package com.example.freevoicestudio

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ready = false
    private lateinit var languageSpinner: Spinner
    private lateinit var voiceSpinner: Spinner
    private lateinit var textInput: EditText
    private lateinit var rateSeek: SeekBar
    private lateinit var pitchSeek: SeekBar
    private lateinit var status: TextView
    private lateinit var exportButton: Button
    private var availableVoices = listOf<android.speech.tts.Voice>()
    private var pendingFile: File? = null
    private var pendingUri: Uri? = null
    private val io = Executors.newSingleThreadExecutor()

    private val languages = listOf(
        "繁體中文（台灣）" to Locale.forLanguageTag("zh-TW"),
        "中文（中國）" to Locale.forLanguageTag("zh-CN"),
        "日本語" to Locale.JAPAN,
        "English (US)" to Locale.US
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        tts = TextToSpeech(this, this)
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 32, 36, 36)
        }
        scroll.addView(panel)
        setContentView(scroll)

        fun label(value: String) {
            panel.addView(TextView(this).apply {
                text = value
                textSize = 15f
                setPadding(0, 22, 0, 8)
            })
        }
        fun button(value: String, action: () -> Unit): Button {
            return Button(this).apply {
                text = value
                isAllCaps = false
                setOnClickListener { action() }
                panel.addView(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
        }

        panel.addView(TextView(this).apply {
            text = "Free Voice Studio"
            textSize = 26f
            gravity = Gravity.CENTER_VERTICAL
        })
        panel.addView(TextView(this).apply {
            text = "免費本機文字轉語音 · 無廣告 · 不連接額度伺服器"
            textSize = 13f
            setPadding(0, 8, 0, 8)
        })

        label("合成語言")
        languageSpinner = Spinner(this)
        languageSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, languages.map { it.first }
        )
        panel.addView(languageSpinner)

        label("手機已安裝的語音")
        voiceSpinner = Spinner(this)
        panel.addView(voiceSpinner)

        label("輸入文字")
        textInput = EditText(this).apply {
            minLines = 5
            gravity = Gravity.TOP
            hint = "在這裡輸入要朗讀的文字……"
            setText("你好，歡迎使用免費本機語音合成。")
        }
        panel.addView(textInput, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        label("語速")
        rateSeek = SeekBar(this).apply { max = 150; progress = 50 }
        panel.addView(rateSeek)
        label("音調")
        pitchSeek = SeekBar(this).apply { max = 150; progress = 50 }
        panel.addView(pitchSeek)

        button("▶ 朗讀") { speakText() }
        exportButton = button("匯出音檔（WAV）") { chooseExportLocation() }
        exportButton.isEnabled = false
        button("停止") { tts?.stop(); updateStatus("已停止") }

        status = TextView(this).apply {
            text = "正在初始化手機語音引擎……"
            textSize = 13f
            setPadding(0, 22, 0, 8)
        }
        panel.addView(status)

        languageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                if (ready) loadVoices()
            }
        }
    }

    override fun onInit(statusCode: Int) {
        runOnUiThread {
            if (statusCode == TextToSpeech.SUCCESS) {
                ready = true
                loadVoices()
                exportButton.isEnabled = true
                updateStatus("語音引擎已就緒。可用聲音取決於手機已安裝的 TTS 語音資料。")
            } else {
                updateStatus("初始化失敗：請到 Android 設定安裝或啟用文字轉語音引擎。")
            }
        }
    }

    private fun loadVoices() {
        val engine = tts ?: return
        val locale = languages[languageSpinner.selectedItemPosition].second
        val voices = engine.voices
            ?.filter { it.locale.language == locale.language }
            ?.sortedWith(compareBy<android.speech.tts.Voice> { it.isNetworkConnectionRequired }.thenBy { it.name })
            ?: emptyList()
        availableVoices = voices
        val names = if (voices.isEmpty()) {
            listOf("此語言尚無已安裝語音")
        } else {
            voices.map { voice ->
                val offline = if (voice.isNetworkConnectionRequired) "（需網路）" else "（可離線）"
                "${voice.name} $offline"
            }
        }
        voiceSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        if (voices.isEmpty()) {
            val result = engine.setLanguage(locale)
            updateStatus(if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED)
                "手機沒有此語言的語音資料。請安裝相應 TTS 語音。" else "使用系統預設語音。")
        } else {
            engine.voice = voices.first()
        }
    }

    private fun applySettings() {
        val engine = tts ?: return
        if (availableVoices.isNotEmpty() && voiceSpinner.selectedItemPosition in availableVoices.indices) {
            engine.voice = availableVoices[voiceSpinner.selectedItemPosition]
        } else {
            engine.language = languages[languageSpinner.selectedItemPosition].second
        }
        engine.setSpeechRate(0.5f + rateSeek.progress / 100f)
        engine.setPitch(0.5f + pitchSeek.progress / 100f)
    }

    private fun speakText() {
        if (!ready) { updateStatus("語音引擎尚未就緒"); return }
        val text = textInput.text.toString().trim()
        if (text.isEmpty()) { updateStatus("請先輸入文字"); return }
        applySettings()
        val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "preview_${System.currentTimeMillis()}")
        updateStatus(if (result == TextToSpeech.SUCCESS) "正在朗讀……" else "朗讀未能開始")
    }

    private fun chooseExportLocation() {
        if (!ready) return
        val text = textInput.text.toString().trim()
        if (text.isEmpty()) { updateStatus("請先輸入文字"); return }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/wav"
            putExtra(Intent.EXTRA_TITLE, "FreeVoice_${System.currentTimeMillis()}.wav")
        }
        startActivityForResult(intent, REQUEST_CREATE)
    }

    @Deprecated("Use of startActivityForResult for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CREATE && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            val text = textInput.text.toString().trim()
            applySettings()
            val temp = File(cacheDir, "speech_${System.currentTimeMillis()}.wav")
            pendingFile = temp
            pendingUri = uri
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onError(utteranceId: String?) {
                    runOnUiThread { updateStatus("音檔合成失敗") }
                }
                override fun onDone(utteranceId: String?) {
                    val target = pendingUri
                    val source = pendingFile
                    if (target != null && source != null) {
                        io.execute {
                            try {
                                contentResolver.openOutputStream(target)?.use { out ->
                                    source.inputStream().use { input -> input.copyTo(out) }
                                }
                                source.delete()
                                runOnUiThread { updateStatus("音檔已匯出") }
                            } catch (e: Exception) {
                                runOnUiThread { updateStatus("匯出失敗：" + (e.message ?: "未知錯誤")) }
                            }
                        }
                    }
                }
            })
            val result = tts?.synthesizeToFile(text, Bundle(), temp, "export_${System.currentTimeMillis()}")
            updateStatus(if (result == TextToSpeech.SUCCESS) "正在合成音檔……" else "無法開始匯出")
        }
    }

    private fun updateStatus(message: String) {
        if (::status.isInitialized) status.text = message
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        io.shutdown()
        super.onDestroy()
    }

    companion object { private const val REQUEST_CREATE = 501 }
}
