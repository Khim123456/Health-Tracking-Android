package com.example.appsk

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.appsk.databinding.ActivityMainBinding
import com.example.appsk.nhacnho.QuanLyNhacNho

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        binding.bottomNav.setupWithNavController(navHostFragment.navController)

        // Đưa các việc nhắc nhở về đúng theo cài đặt của tài khoản đang đăng nhập
        QuanLyNhacNho(this).kichHoatTheoCaiDat()
    }
}