package com.example.myindividualproject

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.myindividualproject.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {
    private var _binding: ActivitySplashBinding? = null
    private val binding get() = checkNotNull(_binding)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivitySplashBinding.inflate(layoutInflater)
        showScreen(binding.root)
        binding.start.setOnClickListener {
            val destination = if (deviceAuth(applicationContext).account == null) {
                LoginActivity::class.java
            } else {
                MainActivity::class.java
            }
            resetTo(destination)
        }
    }

    override fun onDestroy() {
        _binding = null
        super.onDestroy()
    }
}
