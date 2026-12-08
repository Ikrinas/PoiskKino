package com.example.myindividualproject

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.myindividualproject.databinding.ActivityAboutBinding

class AboutActivity : AppCompatActivity() {
    private var _binding: ActivityAboutBinding? = null
    private val binding get() = checkNotNull(_binding)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityAboutBinding.inflate(layoutInflater)
        showScreen(binding.root)
        binding.arrow.setOnClickListener { finish() }
        binding.back.setOnClickListener { finish() }
    }

    override fun onDestroy() {
        _binding = null
        super.onDestroy()
    }
}
