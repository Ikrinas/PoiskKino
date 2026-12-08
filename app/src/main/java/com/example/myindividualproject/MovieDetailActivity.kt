package com.example.myindividualproject

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.myindividualproject.databinding.ActivityMovieDetailBinding
import android.net.Uri
import android.widget.ImageView
import android.widget.MediaController
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible

class MovieDetailActivity : AppCompatActivity() {
    private var _binding: ActivityMovieDetailBinding? = null
    private val binding get() = checkNotNull(_binding)

    private val auth by lazy { deviceAuth(applicationContext) }
    private val preferences by lazy { CinemaPreferences(this, auth) }
    private var movie: Movie? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityMovieDetailBinding.inflate(layoutInflater)
        val movie = movies.find { it.id == intent.getStringExtra(EXTRA_MOVIE_ID) }
        if (movie == null) {
            finish()
            return
        }

        this.movie = movie
        showScreen(binding.root, insetTop = false)
        val arrowMargin = dp(16)
        ViewCompat.setOnApplyWindowInsetsListener(binding.arrow) { view, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout())
            val params = view.layoutParams as android.widget.FrameLayout.LayoutParams
            if (params.topMargin != arrowMargin + safe.top) {
                params.topMargin = arrowMargin + safe.top
                view.layoutParams = params
            }
            insets
        }

        if (movie.hero == movie.poster) binding.poster.scaleType = ImageView.ScaleType.FIT_CENTER
        binding.poster.setImageResource(movie.hero)
        binding.title.setText(movie.title)
        binding.metadata.text = getString(R.string.movie_meta, movie.year, getString(movie.genre), movie.minutes)
        binding.rating.isVisible = movie.rating != null
        binding.rating.text = movie.rating
        binding.rating.contentDescription = getString(R.string.rating, movie.rating)
        binding.rating.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_star, 0, 0, 0)
        binding.rating.compoundDrawablePadding = dp(8)
        binding.description.setText(movie.description)
        binding.arrow.setOnClickListener { finish() }
        binding.favorite.setOnClickListener {
            when (preferences.toggleFavorite(movie)) {
                FavoriteChange.ADDED -> showFavoriteAdded(binding.root)
                FavoriteChange.SIGN_IN_REQUIRED -> offerSignIn(binding.root)
                FavoriteChange.REMOVED -> Unit
            }
            updateFavorite(movie)
        }
        binding.watch.setOnClickListener { playTrailer(movie) }
    }

    override fun onResume() {
        super.onResume()
        movie?.let(::updateFavorite)
    }

    override fun onStop() {
        super.onStop()
        if (binding.trailer.isVisible) {
            binding.trailer.stopPlayback()
            binding.trailer.isVisible = false
        }
    }

    private fun updateFavorite(movie: Movie) {
        val saved = movie.id in preferences.favorites
        binding.favorite.setText(if (saved) R.string.remove_favorite else R.string.add_favorite)
        binding.favorite.setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (saved) R.drawable.ic_heart_filled else R.drawable.ic_heart, 0, 0, 0
        )
        binding.favorite.setBackgroundResource(if (saved) R.drawable.bg_selected else R.drawable.bg_outline)
        binding.favorite.setTextColor(ContextCompat.getColor(this, if (saved) R.color.white else R.color.accent))
        binding.favorite.isSelected = saved
    }

    private fun playTrailer(movie: Movie) {
        if (auth.account == null) {
            offerSignIn(binding.root)
            return
        }
        val resource = resources.getIdentifier("trailer_" + movie.id, "raw", packageName)
        if (resource == 0) {
            Toast.makeText(this, R.string.no_trailer, Toast.LENGTH_SHORT).show()
            return
        }

        val trailer = binding.trailer
        trailer.isVisible = true
        binding.arrow.bringToFront()
        val controller = MediaController(this)
        controller.setAnchorView(trailer)
        trailer.setMediaController(controller)
        trailer.setOnCompletionListener { trailer.isVisible = false }
        trailer.setOnErrorListener { _, _, _ ->
            trailer.isVisible = false
            Toast.makeText(this, R.string.no_trailer, Toast.LENGTH_SHORT).show()
            true
        }
        trailer.setVideoURI(Uri.parse("android.resource://$packageName/$resource"))
        trailer.start()
    }

    companion object {
        const val EXTRA_MOVIE_ID = "movie_id"
    }

    override fun onDestroy() {
        _binding = null
        super.onDestroy()
    }
}
