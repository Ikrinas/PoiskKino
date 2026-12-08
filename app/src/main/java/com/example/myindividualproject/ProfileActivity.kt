package com.example.myindividualproject

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.myindividualproject.databinding.ActivityProfileBinding

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    private val auth by lazy { deviceAuth(applicationContext) }
    private val preferences by lazy { CinemaPreferences(this, auth) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        showScreen(binding.root)
        binding.arrow.setOnClickListener { finish() }
        binding.about.setOnClickListener { startActivity(Intent(this, AboutActivity::class.java)) }
        binding.login.setOnClickListener { startActivity(LoginActivity.fromProfile(this)) }
        binding.register.setOnClickListener { startActivity(LoginActivity.fromProfile(this, register = true)) }
        binding.editProfile.setOnClickListener {
            val account = auth.account ?: return@setOnClickListener
            if (supportFragmentManager.findFragmentByTag(ProfileEditor.TAG) == null) {
                ProfileEditor.newInstance(account).showNow(supportFragmentManager, ProfileEditor.TAG)
            }
        }
        supportFragmentManager.setFragmentResultListener(ProfileEditor.TAG, this) { _, _ -> renderProfile() }
        binding.logout.setOnClickListener {
            auth.signOut()
            resetTo(LoginActivity::class.java)
        }
    }

    override fun onResume() {
        super.onResume()
        renderProfile()
    }

    private fun renderProfile() {
        val account = auth.account
        binding.guestActions.isVisible = account == null
        binding.avatar.isVisible = account != null
        binding.avatar.showAvatar(account?.let { readAvatar(this, it) })
        binding.displayName.isVisible = !account?.displayName.isNullOrBlank()
        binding.displayName.text = account?.displayName
        binding.email.isVisible = account != null
        binding.email.text = account?.email
        binding.logout.isVisible = account != null
        binding.editProfile.isVisible = account != null
        binding.savedMoviesCard.isVisible = account != null

        val saved = preferences.favorites
        val favorites = movies.filter { it.id in saved }
        binding.empty.isVisible = favorites.isEmpty()
        binding.savedMoviesScroll.isVisible = favorites.isNotEmpty()
        renderFavoritePosters(binding.savedMovies, favorites) { movie ->
            if (preferences.toggleFavorite(movie) == FavoriteChange.SIGN_IN_REQUIRED) offerSignIn(binding.root)
            renderProfile()
        }
    }
}
