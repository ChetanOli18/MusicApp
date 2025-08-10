package com.example.mymusicapp.activities;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mymusicapp.FavoritesDbHelper;
import com.example.mymusicapp.R;
import com.example.mymusicapp.adapters.FavoritesAdapter;
import com.example.mymusicapp.models.Song;
import com.example.mymusicapp.services.MusicService;
import com.example.mymusicapp.utils.SongHolder;

import java.util.ArrayList;

public class FavoritesActivity extends AppCompatActivity implements FavoritesAdapter.OnSongClickListener {

    private RecyclerView recyclerView;
    private FavoritesAdapter adapter;
    private FavoritesDbHelper dbHelper;
    private ArrayList<Song> favoriteSongs = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorite);

        recyclerView = findViewById(R.id.recycler_favorites);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        dbHelper = new FavoritesDbHelper(this);
        loadFavorites();

        adapter = new FavoritesAdapter(favoriteSongs, this, this);
        recyclerView.setAdapter(adapter);
    }

    private void loadFavorites() {
        favoriteSongs.clear();
        Cursor cursor = dbHelper.getAllFavorites();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                String uri = cursor.getString(cursor.getColumnIndexOrThrow(FavoritesDbHelper.COLUMN_URI));
                String title = cursor.getString(cursor.getColumnIndexOrThrow(FavoritesDbHelper.COLUMN_TITLE));
                String artist = cursor.getString(cursor.getColumnIndexOrThrow(FavoritesDbHelper.COLUMN_ARTIST));
                int duration = cursor.getInt(cursor.getColumnIndexOrThrow(FavoritesDbHelper.COLUMN_DURATION));

                favoriteSongs.add(new Song(title, artist, uri, duration));
            } while (cursor.moveToNext());
            cursor.close();
        }
    }

    @Override
    public void onSongClick(Song song) {
        SongHolder.songList = favoriteSongs;
        SongHolder.currentIndex = favoriteSongs.indexOf(song);

        // Start MusicService for playback
        Intent serviceIntent = new Intent(this, MusicService.class);
        serviceIntent.setAction(MusicService.ACTION_PLAY);
        serviceIntent.putExtra("song_uri", song.getUri());
        serviceIntent.putExtra("title", song.getTitle());
        serviceIntent.putExtra("artist", song.getArtist());
        startService(serviceIntent);

        // Open PlayerActivity
        Intent playerIntent = new Intent(this, PlayerActivity.class);
        playerIntent.putParcelableArrayListExtra("songs", favoriteSongs);
        playerIntent.putExtra("position", SongHolder.currentIndex);
        startActivity(playerIntent);
    }

    @Override
    public void onSongLongClick(Song song) {
        dbHelper.removeFavorite(song.getUri());
        favoriteSongs.remove(song);
        adapter.notifyDataSetChanged();
        Toast.makeText(this, "Removed from favorites", Toast.LENGTH_SHORT).show();
    }
}
