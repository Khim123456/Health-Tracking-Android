package com.example.appsk.ui.trolyai

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appsk.BuildConfig
import com.example.appsk.R
import com.example.appsk.data.csdl.AppDatabase
import com.example.appsk.data.csdl.TinNhanAi
import com.example.appsk.databinding.ActivityTroLyAiBinding
import com.google.ai.client.generativeai.Chat
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.Content
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Log

class TroLyAiActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTroLyAiBinding
    private lateinit var adapter: TinNhanAdapter
    private lateinit var db: AppDatabase
    private val danhSachTinNhan = mutableListOf<TinNhan>()
    private var phienChat: Chat? = null

    private val model by lazy {
        GenerativeModel(
            modelName = "gemini-4-hydrogen",
            apiKey = BuildConfig.GEMINI_API_KEY
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.e("KIEM_TRA_KEY", "Giá trị API Key là: [${BuildConfig.GEMINI_API_KEY}]")
        binding = ActivityTroLyAiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener { finish() }

        db = AppDatabase.layInstance(this)

        adapter = TinNhanAdapter(danhSachTinNhan)
        binding.rvTinNhan.layoutManager = LinearLayoutManager(this)
        binding.rvTinNhan.adapter = adapter

        binding.btnGui.setOnClickListener {
            guiCauHoi()
        }

        taiLaiLichSuChat()
    }

    private fun taiLaiLichSuChat() {
        // [Sửa lỗi 3] Đẩy tác vụ đọc DB xuống luồng nền IO
        lifecycleScope.launch(Dispatchers.IO) {
            val lichSuDaLuu = db.tinNhanAiDao().layTatCaTinNhan()
            val lichSuGuiChoGemini = mutableListOf<Content>()

            // [Sửa lỗi 2] Lọc bỏ các tin nhắn trùng role liên tiếp để Gemini không báo lỗi 400
            var vaiTroTruocDo = ""
            val lichSuHopLe = lichSuDaLuu.filter { tinNhan ->
                val vaiTroHienTai = if (tinNhan.laCuaNguoiDung) "user" else "model"
                val hopLe = vaiTroHienTai != vaiTroTruocDo
                if (hopLe) vaiTroTruocDo = vaiTroHienTai
                hopLe
            }

            lichSuHopLe.forEach { tinNhan ->
                // Vẫn cập nhật đầy đủ lên màn hình
                danhSachTinNhan.add(TinNhan(tinNhan.noiDung, tinNhan.laCuaNguoiDung))

                // Chỉ nhét dữ liệu đã lọc sạch vào Gemini
                lichSuGuiChoGemini.add(
                    content(role = if (tinNhan.laCuaNguoiDung) "user" else "model") {
                        text(tinNhan.noiDung)
                    }
                )
            }

            // Chuyển về luồng chính để vẽ UI và khởi tạo Chat
            withContext(Dispatchers.Main) {
                adapter.notifyDataSetChanged()
                cuonXuongCuoi()
                phienChat = model.startChat(history = lichSuGuiChoGemini)
            }
        }
    }

    private fun guiCauHoi() {
        val cauHoi = binding.etCauHoi.text.toString().trim()
        if (cauHoi.isEmpty()) return

        themVaoGiaoDienVaLuu(cauHoi, laCuaNguoiDung = true)
        binding.etCauHoi.setText("")
        hienThiDangTai(true)

        lifecycleScope.launch {
            val chat = phienChat ?: model.startChat().also { phienChat = it }
            var soLanThu = 0
            var thanhCong = false

            while (soLanThu < 2 && !thanhCong) {
                try {
                    val phanHoi = chat.sendMessage(cauHoi)
                    val noiDungTraLoi = phanHoi.text ?: getString(R.string.loi_goi_ai)
                    themVaoGiaoDienVaLuu(noiDungTraLoi, laCuaNguoiDung = false)
                    thanhCong = true
                } catch (e: Exception) {
                    soLanThu++
                    if (soLanThu >= 2) {
                        val thongBaoLoi = if (e.message?.contains("UNAVAILABLE") == true || e.message?.contains("503") == true) {
                            "Máy chủ AI đang quá tải, vui lòng thử lại sau ít phút."
                        } else {
                            "Lỗi kết nối: ${e.message}"
                        }
                        themVaoGiaoDienVaLuu(thongBaoLoi, laCuaNguoiDung = false)
                    } else {
                        delay(2000)
                    }
                }
            }
            hienThiDangTai(false)
        }
    }

    private fun themVaoGiaoDienVaLuu(noiDung: String, laCuaNguoiDung: Boolean) {
        adapter.themTinNhan(TinNhan(noiDung, laCuaNguoiDung))
        cuonXuongCuoi()

        // [Sửa lỗi 3] Đẩy tác vụ ghi DB xuống luồng nền IO
        lifecycleScope.launch(Dispatchers.IO) {
            db.tinNhanAiDao().themTinNhan(
                TinNhanAi(
                    noiDung = noiDung,
                    laCuaNguoiDung = laCuaNguoiDung,
                    thoiGianGuiTin = System.currentTimeMillis()
                )
            )
        }
    }

    private fun hienThiDangTai(dangTai: Boolean) {
        binding.progressBar.visibility = if (dangTai) View.VISIBLE else View.GONE
        binding.btnGui.isEnabled = !dangTai
    }

    private fun cuonXuongCuoi() {
        if (danhSachTinNhan.isNotEmpty()) {
            // [Sửa lỗi 4] Phục hồi dấu trừ bị thiếu
            binding.rvTinNhan.scrollToPosition(danhSachTinNhan.size - 1)
        }
    }
}