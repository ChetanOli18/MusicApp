package com.example.mymusicapp.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mymusicapp.R;
import com.example.mymusicapp.models.Song;

import java.util.ArrayList;

public class FavoritesAdapter extends RecyclerView.Adapter<FavoritesAdapter.FavoritesViewHolder> {

    public interface OnSongClickListener {
        void onSongClick(Song song);
        void onSongLongClick(Song song);
    }

    private ArrayList<Song> favoriteSongs;
    private Context context;
    private OnSongClickListener listener;

    public FavoritesAdapter(ArrayList<Song> favoriteSongs, Context context, OnSongClickListener listener) {
        this.favoriteSongs = favoriteSongs;
        this.context = context;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FavoritesViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_favorite_song, parent, false);
        return new FavoritesViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FavoritesViewHolder holder, int position) {
        Song song = favoriteSongs.get(position);
        holder.title.setText(song.getTitle());
        holder.artist.setText(song.getArtist());

        holder.itemView.setOnClickListener(v -> listener.onSongClick(song));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onSongLongClick(song);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return favoriteSongs.size();
    }

    public static class FavoritesViewHolder extends RecyclerView.ViewHolder {
        TextView title, artist;

        public FavoritesViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.favorite_song_title);
            artist = itemView.findViewById(R.id.favorite_song_artist);
        }
    }
}
