package com.example.myindividualproject

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.children
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import com.example.myindividualproject.databinding.ActivityMainBinding
import com.example.myindividualproject.databinding.ItemGenreFilterBinding
import java.util.Locale


class MainActivity : AppCompatActivity() {
    private var _binding: ActivityMainBinding? = null
    private val binding get() = checkNotNull(_binding)

    private val auth by lazy { deviceAuth(applicationContext) }
    private val preferences by lazy { CinemaPreferences(this, auth) }
    private var favoritesMode = false
    private var selectedGenre = 0
    private val movieAdapter = MovieAdapter(
        openMovie = { openMovie(it) },
        toggleFavorite = { movie ->
            when (preferences.toggleFavorite(movie)) {
                FavoriteChange.ADDED -> showFavoriteAdded(binding.root, binding.navBar)
                FavoriteChange.SIGN_IN_REQUIRED -> offerSignIn(binding.root)
                FavoriteChange.REMOVED -> Unit
            }
            renderCatalog()
        }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityMainBinding.inflate(layoutInflater)
        showScreen(binding.root)
        favoritesMode = savedInstanceState?.getBoolean(KEY_FAVORITES) ?: false
        selectedGenre = savedInstanceState?.getInt(KEY_GENRE) ?: 0
        bindGenreFilters()
        binding.clearSearch.setOnClickListener { binding.search.text.clear() }
        binding.resetFilters.setOnClickListener {
            selectedGenre = 0
            binding.genreScroll.scrollTo(0, 0)
            if (binding.search.text.isEmpty()) renderCatalog(resetScroll = true)
            else binding.search.text.clear()
        }
        binding.catalog.layoutManager = GridLayoutManager(this, 2)
        binding.catalog.adapter = movieAdapter
        binding.about.setOnClickListener { startActivity(Intent(this, AboutActivity::class.java)) }
        binding.profile.setOnClickListener { startActivity(Intent(this, ProfileActivity::class.java)) }
        binding.home.setOnClickListener { switchMode(false) }
        binding.favorites.setOnClickListener { switchMode(true) }
        binding.search.doAfterTextChanged { renderCatalog(resetScroll = true) }
    }

    override fun onResume() {
        super.onResume()
        renderCatalog()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_FAVORITES, favoritesMode)
        outState.putInt(KEY_GENRE, selectedGenre)
        super.onSaveInstanceState(outState)
    }

    private fun switchMode(favorites: Boolean) {
        if (favorites && auth.account == null) {
            offerSignIn(binding.root)
            return
        }
        if (favoritesMode == favorites) return
        favoritesMode = favorites
        binding.search.clearFocus()
        WindowInsetsControllerCompat(window, binding.root).hide(WindowInsetsCompat.Type.ime())
        renderCatalog(resetScroll = true)
    }

    private fun bindGenreFilters() {
        val genres = listOf(0) + movies.map { it.genre }.distinct()
        genres.forEach { genre ->
            val filter = ItemGenreFilterBinding.inflate(layoutInflater, binding.genres, false).root
            filter.tag = genre
            filter.setText(when (genre) {
                0 -> R.string.all_genres
                R.string.comedy -> R.string.comedy_filter
                else -> genre
            })
            filter.setOnClickListener {
                selectedGenre = genre
                renderCatalog(resetScroll = true)
            }
            binding.genres.addView(filter)
        }
    }

    private fun renderCatalog(resetScroll: Boolean = false) {
        if (auth.account == null) favoritesMode = false
        val query = binding.search.text.toString().normalizedTitle()
        val saved = preferences.favorites
        val selection = if (favoritesMode) {
            movies.filter { it.id in saved }
        } else {
            movies.filter {
                (selectedGenre == 0 || it.genre == selectedGenre) &&
                    getString(it.title).normalizedTitle().contains(query)
            }
        }
        binding.searchBox.isInvisible = favoritesMode
        binding.genreScroll.isVisible = !favoritesMode
        binding.clearSearch.isVisible = binding.search.text.isNotEmpty()
        binding.genres.children.forEach { it.isSelected = it.tag == selectedGenre }
        binding.resetFilters.isVisible = !favoritesMode && selection.isEmpty()
        binding.sectionTitle.setText(if (favoritesMode) R.string.favorites else R.string.popular)
        binding.empty.setText(if (favoritesMode) R.string.no_favorite else R.string.no_results)
        binding.empty.isVisible = selection.isEmpty()
        binding.catalog.isVisible = selection.isNotEmpty()
        movieAdapter.submitList(selection.map { MovieCard(it, it.id in saved) }) {
            if (resetScroll) _binding?.catalog?.scrollToPosition(0)
        }
        styleNav(binding.home, !favoritesMode)
        styleNav(binding.favorites, favoritesMode)
    }

    private fun String.normalizedTitle(): String = trim().lowercase(Locale.ROOT).replace('ё', 'е')

    private fun styleNav(view: TextView, selected: Boolean) {
        val color = ContextCompat.getColor(this, if (selected) R.color.accent else R.color.white)
        view.isSelected = selected
        view.setTextColor(color)
        view.compoundDrawableTintList = ColorStateList.valueOf(color)
    }

    private companion object {
        const val KEY_FAVORITES = "favorites_mode"
        const val KEY_GENRE = "selected_genre"
    }

    override fun onDestroy() {
        _binding = null
        super.onDestroy()
    }
}
