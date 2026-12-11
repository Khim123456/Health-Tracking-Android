package com.example.appsk.ui.caidat

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.appsk.BuildConfig
import com.example.appsk.R
import com.example.appsk.data.QuanLyBuocChan
import com.example.appsk.databinding.ActivityCaiDatBinding
import com.example.appsk.nhacnho.QuanLyNhacNho
import com.google.android.material.switchmaterial.SwitchMaterial

class CaiDatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCaiDatBinding
    private lateinit var quanLyNhacNho: QuanLyNhacNho
    private lateinit var quanLyBuocChan: QuanLyBuocChan

    // Loại nhắc nhở đang chờ người dùng trả lời hộp thoại xin quyền thông báo
    private var loaiDangChoQuyen: String? = null

    // Tránh kích hoạt sự kiện công tắc khi chính code đang đặt trạng thái
    private var dangNapGiaoDien = false

    private val xinQuyenThongBao = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { duocCap ->
        val loai = loaiDangChoQuyen
        loaiDangChoQuyen = null
        if (loai == null) return@registerForActivityResult

        if (duocCap) {
            quanLyNhacNho.datTrangThai(loai, true)
        } else {
            datCongTac(loai, false)
            Toast.makeText(this, getString(R.string.cd_can_quyen_thong_bao), Toast.LENGTH_LONG).show()
        }
        capNhatCanhBaoQuyen()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCaiDatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        quanLyNhacNho = QuanLyNhacNho(this)
        quanLyBuocChan = QuanLyBuocChan(this)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.tvPhienBan.text = getString(R.string.cd_phien_ban, BuildConfig.VERSION_NAME)

        napGiaoDien()

        binding.btnLuuMucTieu.setOnClickListener { luuMucTieuBuoc() }
        binding.btnMoCaiDatThongBao.setOnClickListener { moCaiDatThongBaoHeThong() }

        QuanLyNhacNho.TAT_CA_LOAI.forEach { loai ->
            congTac(loai).setOnCheckedChangeListener { _, bat ->
                if (!dangNapGiaoDien) khiDoiCongTac(loai, bat)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        capNhatCanhBaoQuyen()
    }

    // ------------------------------------------------------------ Hiển thị

    private fun napGiaoDien() {
        dangNapGiaoDien = true
        binding.etMucTieuBuoc.setText(quanLyBuocChan.docMucTieuBuoc().toString())
        QuanLyNhacNho.TAT_CA_LOAI.forEach { loai ->
            congTac(loai).isChecked = quanLyNhacNho.dangBat(loai)
        }
        dangNapGiaoDien = false
    }

    private fun congTac(loai: String): SwitchMaterial = when (loai) {
        QuanLyNhacNho.LOAI_NUOC -> binding.switchNuoc
        QuanLyNhacNho.LOAI_VAN_DONG -> binding.switchVanDong
        else -> binding.switchXuHuong
    }

    private fun datCongTac(loai: String, bat: Boolean) {
        dangNapGiaoDien = true
        congTac(loai).isChecked = bat
        dangNapGiaoDien = false
    }

    // ------------------------------------------------------------ Mục tiêu bước chân

    private fun luuMucTieuBuoc() {
        val soBuoc = binding.etMucTieuBuoc.text.toString().trim().toIntOrNull()
        if (soBuoc == null || soBuoc !in 1000..50000) {
            binding.tilMucTieuBuoc.error = getString(R.string.cd_loi_muc_tieu)
            return
        }
        binding.tilMucTieuBuoc.error = null
        quanLyBuocChan.luuMucTieuBuoc(soBuoc)
        Toast.makeText(this, getString(R.string.cd_da_luu_muc_tieu), Toast.LENGTH_SHORT).show()
    }

    // ------------------------------------------------------------ Thông báo

    private fun khiDoiCongTac(loai: String, bat: Boolean) {
        if (!bat) {
            quanLyNhacNho.datTrangThai(loai, false)
            capNhatCanhBaoQuyen()
            return
        }

        if (thieuQuyenThongBao()) {
            loaiDangChoQuyen = loai
            xinQuyenThongBao.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            quanLyNhacNho.datTrangThai(loai, true)
            capNhatCanhBaoQuyen()
        }
    }

    private fun thieuQuyenThongBao(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
    }

    /** Hiện cảnh báo khi có mục đang bật nhưng thông báo của app bị tắt trong hệ thống. */
    private fun capNhatCanhBaoQuyen() {
        val coMucDangBat = QuanLyNhacNho.TAT_CA_LOAI.any { quanLyNhacNho.dangBat(it) }
        val thongBaoDuocPhep = NotificationManagerCompat.from(this).areNotificationsEnabled()
        binding.khungCanhBaoQuyen.visibility =
            if (coMucDangBat && !thongBaoDuocPhep) View.VISIBLE else View.GONE
    }

    private fun moCaiDatThongBaoHeThong() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        }
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.cd_khong_mo_duoc_cai_dat), Toast.LENGTH_SHORT).show()
        }
    }
}