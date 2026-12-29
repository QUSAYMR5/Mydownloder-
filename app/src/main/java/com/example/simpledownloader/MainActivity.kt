package com.example.simpledownloader

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etUrl = findViewById<EditText>(R.id.etUrl)
        val rbVideo = findViewById<RadioButton>(R.id.rbVideo)
        val spinnerQuality = findViewById<Spinner>(R.id.spinnerQuality)
        val rbSurround = findViewById<RadioButton>(R.id.rbSurround)
        val btnDownload = findViewById<Button>(R.id.btnDownload)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)

        val qualities = listOf("أفضل جودة (Auto)", "1080p", "720p", "480p")
        spinnerQuality.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, qualities)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                YoutubeDL.getInstance().init(applicationContext)
                FFmpeg.getInstance().init(applicationContext)
                withContext(Dispatchers.Main) {
                    tvStatus.text = "الحالة: جاهز"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvStatus.text = "خطأ في التهيئة: ${e.message}"
                }
            }
        }

        btnDownload.setOnClickListener {
            val url = etUrl.text.toString().trim()
            if (url.isEmpty()) {
                Toast.makeText(this, "الرجاء إدخال رابط", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isVideo = rbVideo.isChecked
            val quality = spinnerQuality.selectedItem.toString()
            val isSurround = rbSurround.isChecked

            progressBar.visibility = View.VISIBLE
            progressBar.progress = 0
            btnDownload.isEnabled = false
            tvStatus.text = "الحالة: جاري التحميل..."

            val outDir = File("/sdcard/Download/MyDownloader")
            if (!outDir.exists()) outDir.mkdirs()

            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val request = YoutubeDLRequest(url)
                    request.addOption("-o", "${outDir.absolutePath}/%(title)s.%(ext)s")

                    if (isVideo) {
                        when (quality) {
                            "1080p" -> request.addOption("-f", "bestvideo[height<=1080]+bestaudio/best")
                            "720p" -> request.addOption("-f", "bestvideo[height<=720]+bestaudio/best")
                            "480p" -> request.addOption("-f", "bestvideo[height<=480]+bestaudio/best")
                            else -> request.addOption("-f", "bestvideo+bestaudio/best")
                        }
                        request.addOption("--merge-output-format", "mp4")
                    } else {
                        request.addOption("-x")
                        request.addOption("--audio-format", "mp3")
                        request.addOption("--audio-quality", "0")
                    }

                    if (isSurround) {
                        request.addOption("--postprocessor-args", "ffmpeg:-af pan=stereo|FL=FC+0.30*FL+0.30*BL|FR=FC+0.30*FR+0.30*BR")
                    } else {
                        request.addOption("--postprocessor-args", "ffmpeg:-ac 1")
                    }

                    YoutubeDL.getInstance().execute(request) { progress, _, _ ->
                        runOnUiThread {
                            progressBar.progress = progress.toInt()
                            tvStatus.text = "جاري التنزيل: ${progress.toInt()}%"
                        }
                    }

                    withContext(Dispatchers.Main) {
                        tvStatus.text = "تم التنزيل بنجاح في Download/MyDownloader"
                        btnDownload.isEnabled = true
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        tvStatus.text = "فشل التنزيل: ${e.message}"
                        btnDownload.isEnabled = true
                    }
                }
            }
        }
    }
}
