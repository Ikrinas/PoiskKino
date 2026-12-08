package com.example.myindividualproject

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.myindividualproject.databinding.ItemMovieBinding

internal data class MovieCard(val movie: Movie, val favorite: Boolean)

internal class MovieAdapter(
    private val openMovie: (Movie) -> Unit,
    private val toggleFavorite: (Movie) -> Unit
) : ListAdapter<MovieCard, MovieAdapter.Holder>(MovieDiff) {

    init {
        stateRestorationPolicy = RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val item = ItemMovieBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(item)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val card = getItem(position)
        holder.item.bindMovie(card.movie, card.favorite)
        holder.item.root.setOnClickListener { openMovie(card.movie) }
        holder.item.favoriteHeart.setOnClickListener { toggleFavorite(card.movie) }
    }

    class Holder(val item: ItemMovieBinding) : RecyclerView.ViewHolder(item.root)

    private object MovieDiff : DiffUtil.ItemCallback<MovieCard>() {
        override fun areItemsTheSame(oldItem: MovieCard, newItem: MovieCard) =
            oldItem.movie.id == newItem.movie.id

        override fun areContentsTheSame(oldItem: MovieCard, newItem: MovieCard) = oldItem == newItem
    }
}
