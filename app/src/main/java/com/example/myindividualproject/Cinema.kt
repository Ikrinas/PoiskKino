package com.example.myindividualproject

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.core.view.isVisible
import com.example.myindividualproject.databinding.ItemMovieBinding
import com.google.android.material.snackbar.Snackbar

internal enum class FavoriteChange { ADDED, REMOVED, SIGN_IN_REQUIRED }

internal class CinemaPreferences(context: Context, private val auth: AuthService) {
    private val preferences = context.getSharedPreferences("poisk_kino", Context.MODE_PRIVATE)

    // The old "favorites" set still exists under its original key with no known owner.
    private fun Account.favoritesKey() = "favorites:$projectId:$uid"

    val favorites: Set<String>
        get() {
            val account = auth.account ?: return emptySet()
            return preferences.getStringSet(account.favoritesKey(), emptySet()).orEmpty()
        }

    fun toggleFavorite(movie: Movie): FavoriteChange {
        val account = auth.account ?: return FavoriteChange.SIGN_IN_REQUIRED
        val key = account.favoritesKey()
        val updated = preferences.getStringSet(key, emptySet()).orEmpty().toMutableSet()
        val added = updated.add(movie.id)
        if (!added) updated.remove(movie.id)
        preferences.edit().putStringSet(key, updated).apply()
        return if (added) FavoriteChange.ADDED else FavoriteChange.REMOVED
    }
}

internal fun showFavoriteAdded(root: View, anchor: View? = null) {
    val snackbar = Snackbar.make(root, R.string.favorite_added, Snackbar.LENGTH_SHORT)
        .setBackgroundTint(ContextCompat.getColor(root.context, R.color.surface))
        .setTextColor(ContextCompat.getColor(root.context, R.color.white))
    if (anchor?.isShown == true) snackbar.setAnchorView(anchor)
    snackbar.show()
}

internal fun AppCompatActivity.offerSignIn(root: View) {
    Snackbar.make(root, R.string.auth_required, Snackbar.LENGTH_LONG)
        .setAction(R.string.login) { startActivity(LoginActivity.fromCatalog(this)) }
        .show()
}

internal data class Movie(
    val id: String,
    val title: Int,
    val year: Int,
    val genre: Int,
    val minutes: Int,
    val rating: String?,
    val description: Int,
    val poster: Int,
    val hero: Int = poster
)

internal val movies = listOf(
    Movie("orbit", R.string.orbit, 2025, R.string.scifi, 112, "7.8",
        R.string.orbit_description, R.drawable.poster_orbit, R.drawable.hero_orbit),
    Movie("horizon", R.string.horizon, 2024, R.string.adventure, 106, "8.1",
        R.string.horizon_description, R.drawable.poster_horizon),
    Movie("neon", R.string.neon, 2025, R.string.thriller, 101, "7.5",
        R.string.neon_description, R.drawable.poster_neon),
    Movie("interstellar", R.string.interstellar, 2014, R.string.scifi, 169, "8.7",
        R.string.interstellar_description, R.drawable.poster_interstellar),
    Movie("odyssey", R.string.odyssey, 2026, R.string.adventure, 172, null,
        R.string.odyssey_description, R.drawable.poster_odyssey),
    Movie("hunger_games", R.string.hunger_games, 2012, R.string.scifi, 142, "7.2",
        R.string.hunger_games_description, R.drawable.poster_hunger_games),
    Movie("home_alone", R.string.home_alone, 1990, R.string.comedy, 103, "7.7",
        R.string.home_alone_description, R.drawable.poster_home_alone),
    Movie("inception", R.string.inception, 2010, R.string.scifi, 148, "8.8",
        R.string.inception_description, R.drawable.poster_placeholder),
    Movie("walle", R.string.walle, 2008, R.string.animation, 98, "8.4",
        R.string.walle_description, R.drawable.poster_placeholder),
    Movie("general", R.string.general, 1926, R.string.comedy, 75, "8.1",
        R.string.general_description, R.drawable.poster_placeholder),
    Movie("kid", R.string.kid, 1921, R.string.comedy, 68, "8.2",
        R.string.kid_description, R.drawable.poster_placeholder),
    Movie("metropolis", R.string.metropolis, 1927, R.string.scifi, 153, "8.3",
        R.string.metropolis_description, R.drawable.poster_placeholder),
    Movie("sherlock_jr", R.string.sherlock_jr, 1924, R.string.comedy, 45, "8.2",
        R.string.sherlock_jr_description, R.drawable.poster_placeholder),
    Movie("city_lights", R.string.city_lights, 1931, R.string.comedy, 87, "8.5",
        R.string.city_lights_description, R.drawable.poster_placeholder)
)

internal fun AppCompatActivity.showScreen(root: View, insetTop: Boolean = true) {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    )
    setContentView(root)
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val safe = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
        view.setPadding(safe.left, if (insetTop) safe.top else 0, safe.right, maxOf(safe.bottom, ime.bottom))
        insets
    }
    root.doOnAttach { ViewCompat.requestApplyInsets(it) }
}

internal fun AppCompatActivity.resetTo(destination: Class<out AppCompatActivity>) {
    startActivity(Intent(this, destination).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    finish()
}

internal fun AppCompatActivity.openMovie(movie: Movie) {
    startActivity(Intent(this, MovieDetailActivity::class.java).putExtra(MovieDetailActivity.EXTRA_MOVIE_ID, movie.id))
}

internal fun ItemMovieBinding.bindMovie(movie: Movie, favorite: Boolean) {
    val context = root.context
    poster.setImageResource(movie.poster)
    title.setText(movie.title)
    metadata.text = context.getString(R.string.movie_line, movie.year, context.getString(movie.genre))
    favoriteHeart.isSelected = favorite
    favoriteHeart.setImageResource(if (favorite) R.drawable.ic_heart_filled else R.drawable.ic_heart)
    favoriteHeart.contentDescription = context.getString(
        if (favorite) R.string.remove_movie_favorite else R.string.add_movie_favorite,
        context.getString(movie.title)
    )
    rating.isVisible = movie.rating != null
    rating.text = movie.rating
    rating.contentDescription = context.getString(R.string.rating, movie.rating)
    val star = ContextCompat.getDrawable(context, R.drawable.ic_star)
    star?.setBounds(0, 0, context.dp(12), context.dp(12))
    rating.setCompoundDrawablesRelative(star, null, null, null)
}

internal fun AppCompatActivity.renderFavoritePosters(
    container: LinearLayout,
    selection: List<Movie>,
    toggleFavorite: (Movie) -> Unit
) {
    container.removeAllViews()
    selection.forEach { movie ->
        val item = ItemMovieBinding.inflate(layoutInflater, container, false)
        item.bindMovie(movie, favorite = true)
        item.favoriteHeart.setOnClickListener { toggleFavorite(movie) }
        item.copy.isVisible = false
        item.root.contentDescription = getString(movie.title)
        (item.root.layoutParams as LinearLayout.LayoutParams).apply {
            width = dp(114)
            marginEnd = dp(8)
        }
        item.posterFrame.layoutParams.height = dp(151)
        item.root.setOnClickListener { openMovie(movie) }
        container.addView(item.root)
    }
}

internal fun Context.dp(value: Int): Int =
    (value * resources.displayMetrics.density + 0.5f).toInt()
