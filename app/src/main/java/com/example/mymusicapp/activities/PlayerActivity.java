package com.example.mymusicapp.activities;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.mymusicapp.R;
import com.example.mymusicapp.FavoritesDbHelper;
import com.example.mymusicapp.models.Song;
import com.example.mymusicapp.services.MusicService;
import com.example.mymusicapp.utils.SongHolder;

import java.util.ArrayList;

public class PlayerActivity extends AppCompatActivity {

    private ImageView albumArt;
    private Animation rotateAnimation;

    private SeekBar seekBar;
    private ImageButton nextBtn, prevBtn, playPauseBtn, favoriteBtn, btnFavoritesList, repeatBtn, shuffleBtn;

    private boolean isShuffle = false;
    private int repeatMode = 0; // 0 = OFF, 1 = REPEAT_ONE, 2 = REPEAT_ALL
    private TextView titleText, artistText;
    private TextView startTimeText, endTimeText;

    private Handler handler = new Handler();

    private ArrayList<Song> songList;
    private int currentSongIndex = 0;
    private boolean isPlaying = true;

    private FavoritesDbHelper dbHelper;
    private ArrayList<Song> getSongList;
    private int getCurrentSongIndex;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);

        songList = getIntent().getParcelableArrayListExtra("songs");
        currentSongIndex = getIntent().getIntExtra("position", 0);

        if (songList == null || songList.isEmpty()) {
            Toast.makeText(this, "No songs available", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        SongHolder.songList = songList;
        SongHolder.currentIndex = currentSongIndex;

        dbHelper = new FavoritesDbHelper(this);

        seekBar = findViewById(R.id.seek_bar);
        nextBtn = findViewById(R.id.btn_next);
        prevBtn = findViewById(R.id.btn_prev);
        playPauseBtn = findViewById(R.id.play_pause_btn);
        favoriteBtn = findViewById(R.id.btn_favorite);
        btnFavoritesList = findViewById(R.id.btn_favorites_list);
        titleText = findViewById(R.id.player_song_title);
        artistText = findViewById(R.id.player_song_artist);
        startTimeText = findViewById(R.id.start_time);
        endTimeText = findViewById(R.id.finish_time);
        albumArt = findViewById(R.id.album_art);
        repeatBtn = findViewById(R.id.btn_repeat);
        shuffleBtn = findViewById(R.id.btn_shuffle);

        rotateAnimation = AnimationUtils.loadAnimation(this, R.anim.rotate_album);
        rotateAnimation.setRepeatCount(Animation.INFINITE);

        playSong(currentSongIndex);

        dbHelper = new FavoritesDbHelper(this);

        btnFavoritesList.setOnClickListener(v -> {

            Intent intent = new Intent(PlayerActivity.this, FavoritesActivity.class);
            startActivity(intent);

        });

        playPauseBtn.setOnClickListener(v -> togglePlayPause());

        nextBtn.setOnClickListener(v -> {
            if (currentSongIndex < songList.size() - 1) {
                currentSongIndex++;
                SongHolder.currentIndex = currentSongIndex;
                playSong(currentSongIndex);
            } else {
                Toast.makeText(this, "This is the last song", Toast.LENGTH_SHORT).show();
            }
        });

        prevBtn.setOnClickListener(v -> {
            if (currentSongIndex > 0) {
                currentSongIndex--;
                SongHolder.currentIndex = currentSongIndex;
                playSong(currentSongIndex);
            } else {
                Toast.makeText(this, "This is the first song", Toast.LENGTH_SHORT).show();
            }
        });

        shuffleBtn.setOnClickListener(v -> {
            isShuffle = !isShuffle; // Toggle state

            if (isShuffle){
                shuffleBtn.setImageResource(R.drawable.ic_shuffle_on); //Active shuffle icom
                Toast.makeText(this,"Shuffle ON",Toast.LENGTH_SHORT).show();
            }else {
                shuffleBtn.setImageResource(R.drawable.ic_shuffle); // Default shuffle icon
                Toast.makeText(this,"Shuffle OFF",Toast.LENGTH_SHORT).show();
            }

            // Send shuffle state to MusicService
            Intent intent = new Intent(this, MusicService.class);
            intent.setAction("SET_SHUFFLE_MODE");
            intent.putExtra("shuffle_mode", isShuffle);
            startService(intent);
        });

        repeatBtn.setOnClickListener(v ->{
            repeatMode =(repeatMode + 1)%3; // Cycle through 0 -> 1 -> 2 -> 0
            switch (repeatMode) {
                case 0:
                    repeatBtn.setImageResource(R.drawable.ic_repeat); // Default icon
                    Toast.makeText(this, "Repeat OFF", Toast.LENGTH_SHORT).show();
                    break;
                case 1:
                    repeatBtn.setImageResource(R.drawable.ic_repeat_one); // Repeat one icon
                    Toast.makeText(this, "Repeat One", Toast.LENGTH_SHORT).show();
                    break;
                case 2:
                    repeatBtn.setImageResource(R.drawable.ic_repeat_all); // Repeat all icon
                    Toast.makeText(this, "Repeat All", Toast.LENGTH_SHORT).show();
                    break;


            }
            // Send repeat mode to MusicService
            Intent intent = new Intent(this, MusicService.class);
            intent.setAction("SET_REPEAT_MODE");
            intent.putExtra("repeat_mode", repeatMode);
            startService(intent);
        });

        favoriteBtn.setOnClickListener(v -> toggleFavorite());

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    startTimeText.setText(formatTime(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                int position = seekBar.getProgress();
                Intent intent = new Intent("SEEK_TO");
                intent.putExtra("position", position);
                sendBroadcast(intent);
            }
        });

        registerReceiver(songMetaReceiver, new IntentFilter("MUSIC_META_CHANGED"));
        registerReceiver(progressReceiver, new IntentFilter("MUSIC_PROGRESS"));
    }

    private final BroadcastReceiver progressReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int position = intent.getIntExtra("currentPosition", 0);
            int duration = intent.getIntExtra("duration", 0);

            seekBar.setMax(duration);
            seekBar.setProgress(position);

            startTimeText.setText(formatTime(position));
            endTimeText.setText(formatTime(duration));
        }
    };

    private final BroadcastReceiver songMetaReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String title = intent.getStringExtra("title");
            String artist = intent.getStringExtra("artist");
            if (title != null && artist != null) {
                titleText.setText(title);
                artistText.setText(artist);
            }
        }
    };

    private void togglePlayPause() {
        Intent intent = new Intent(this, MusicService.class);
        if (isPlaying) {
            intent.setAction(MusicService.ACTION_PAUSE);
            playPauseBtn.setImageResource(android.R.drawable.ic_media_play);
            albumArt.clearAnimation();
        } else {
            intent.setAction(MusicService.ACTION_RESUME);
            playPauseBtn.setImageResource(android.R.drawable.ic_media_pause);
            albumArt.startAnimation(rotateAnimation);
        }
        startService(intent);
        isPlaying = !isPlaying;
    }

    private void playSong(int index) {
        Song song = songList.get(index);

        titleText.setText(song.getTitle());
        artistText.setText(song.getArtist());
        albumArt.startAnimation(rotateAnimation);
        isPlaying = true;
        playPauseBtn.setImageResource(android.R.drawable.ic_media_pause);

        Intent serviceIntent = new Intent(this, MusicService.class);
        serviceIntent.setAction(MusicService.ACTION_PLAY);
        serviceIntent.putExtra("song_uri", song.getUri());
        serviceIntent.putExtra("title", song.getTitle());
        serviceIntent.putExtra("artist", song.getArtist());
        startService(serviceIntent);

        updateFavoriteIcon(song);
    }

    /** Toggle Favorite Status */
    private void toggleFavorite() {
        Song song = songList.get(currentSongIndex);
        boolean isFavorite = dbHelper.isFavorite(song.getUri());
        if (isFavorite) {
            dbHelper.removeFavorite(song.getUri());
            Toast.makeText(this, "Removed from Favorites", Toast.LENGTH_SHORT).show();
        } else {
            dbHelper.setFavoriteStatus(song, true);
            Toast.makeText(this, "Added to Favorites", Toast.LENGTH_SHORT).show();
        }
        updateFavoriteIcon(song);
    }

    /** Update Icon Based on Favorite Status */
    private void updateFavoriteIcon(Song song) {
        if (dbHelper.isFavorite(song.getUri())) {
            favoriteBtn.setImageResource(R.drawable.ic_favorite); // Filled Heart
            favoriteBtn.setColorFilter(getResources().getColor(android.R.color.holo_red_light));
        } else {
            favoriteBtn.setImageResource(R.drawable.ic_favorite_border); // Outline Heart
            favoriteBtn.setColorFilter(getResources().getColor(android.R.color.white));
        }
    }

    private String formatTime(long millis) {
        int minutes = (int) (millis / 1000) / 60;
        int seconds = (int) (millis / 1000) % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        unregisterReceiver(progressReceiver);
        unregisterReceiver(songMetaReceiver);
    }
}
