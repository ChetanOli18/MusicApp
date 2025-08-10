package com.example.mymusicapp.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.media.app.NotificationCompat.MediaStyle;

import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;

import com.example.mymusicapp.R;
import com.example.mymusicapp.activities.PlayerActivity;
import com.example.mymusicapp.models.Song;
import com.example.mymusicapp.utils.SongHolder;

public class MusicService extends Service {

    public static final String CHANNEL_ID = "music_channel";

    public static final String ACTION_PLAY = "ACTION_PLAY";
    public static final String ACTION_PAUSE = "ACTION_PAUSE";
    public static final String ACTION_RESUME = "ACTION_RESUME";
    public static final String ACTION_NEXT = "ACTION_NEXT";
    public static final String ACTION_PREVIOUS = "ACTION_PREVIOUS";

    private MediaPlayer mediaPlayer;
    private String currentUri = "";
    private String currentTitle = "";
    private String currentArtist = "";
    private int repeatMode = 0;
    private boolean isShuffle = false;

    private MediaSessionCompat mediaSession;
    private Handler timeHandler = new Handler();

    private Runnable timeRunnable = new Runnable() {
        @Override
        public void run() {
            if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                Intent intent = new Intent("MUSIC_PROGRESS");
                intent.putExtra("currentPosition", mediaPlayer.getCurrentPosition());
                intent.putExtra("duration", mediaPlayer.getDuration());
                sendBroadcast(intent);
                timeHandler.postDelayed(this, 1000);
            }
        }
    };

    private final BroadcastReceiver seekReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("SEEK_TO".equals(intent.getAction())) {
                int position = intent.getIntExtra("position", 0);
                if (mediaPlayer != null) {
                    mediaPlayer.seekTo(position);
                }
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        mediaSession = new MediaSessionCompat(this, "MusicService");
        mediaSession.setCallback(mediaSessionCallback);
        mediaSession.setActive(true);

        // Register seek receiver
        IntentFilter filter = new IntentFilter("SEEK_TO");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(seekReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(seekReceiver, filter);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) return START_NOT_STICKY;

        switch (intent.getAction()) {
            case ACTION_PLAY:
                currentUri = intent.getStringExtra("song_uri");
                currentTitle = intent.getStringExtra("title");
                currentArtist = intent.getStringExtra("artist");
                play(currentUri);
                break;

            case ACTION_PAUSE:
                pause();
                break;

            case ACTION_RESUME:
                resume();
                break;

            case "SET_SHUFFLE_MODE":
                isShuffle = intent.getBooleanExtra("shuffle_mode", false);
                break;

            case "SET_REPEAT_MODE":
                repeatMode = intent.getIntExtra("repeat_mode", 0);
                break;

            case ACTION_NEXT:
                mediaSession.getController().getTransportControls().skipToNext();
                break;

            case ACTION_PREVIOUS:
                mediaSession.getController().getTransportControls().skipToPrevious();
                break;

        }
        return START_STICKY;
    }

    private void play(String uriString) {
        if (mediaPlayer != null) {
            mediaPlayer.release();
        }

        mediaPlayer = MediaPlayer.create(this, Uri.parse(uriString));

        if (mediaPlayer != null) {
            mediaPlayer.start();
            timeHandler.post(timeRunnable);
            setPlaybackState(PlaybackStateCompat.STATE_PLAYING);
            showNotification(true);

            // Send broadcast for UI update
            Intent infoIntent = new Intent("MUSIC_META_CHANGED");
            infoIntent.putExtra("title", currentTitle);
            infoIntent.putExtra("artist", currentArtist);
            sendBroadcast(infoIntent);
        }

        mediaPlayer.setOnCompletionListener(mp -> {
            if (repeatMode == 1) {
                // Repeat current song
                play(currentUri);

            } else if (repeatMode == 2) {
                // Repeat all songs in the playlist
                if (SongHolder.songList != null && !SongHolder.songList.isEmpty()) {
                    SongHolder.currentIndex++;
                    if (SongHolder.currentIndex >= SongHolder.songList.size()) {
                        SongHolder.currentIndex = 0; // Start from the first song
                    }
                    Song nextSong = SongHolder.songList.get(SongHolder.currentIndex);
                    currentTitle = nextSong.getTitle();
                    currentArtist = nextSong.getArtist();
                    play(nextSong.getUri());
                }

            } else {
                // No repeat mode
                if (isShuffle) {
                    // Shuffle mode → pick a random song
                    SongHolder.currentIndex = new java.util.Random().nextInt(SongHolder.songList.size());
                    Song nextSong = SongHolder.songList.get(SongHolder.currentIndex);
                    currentTitle = nextSong.getTitle();
                    currentArtist = nextSong.getArtist();
                    play(nextSong.getUri());

                } else {
                    // Normal next song
                    if (SongHolder.currentIndex < SongHolder.songList.size() - 1) {
                        SongHolder.currentIndex++;
                        Song nextSong = SongHolder.songList.get(SongHolder.currentIndex);
                        currentTitle = nextSong.getTitle();
                        currentArtist = nextSong.getArtist();
                        play(nextSong.getUri());
                    } else {
                        // End of playlist
                        stopSelf();
                    }
                }
            }


        mediaSession.getController().getTransportControls().skipToNext();
        });

        }

    private void pause() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            timeHandler.removeCallbacks(timeRunnable);
            setPlaybackState(PlaybackStateCompat.STATE_PAUSED);
            showNotification(false);
        }
    }

    private void resume() {
        if (mediaPlayer != null && !mediaPlayer.isPlaying()) {
            mediaPlayer.start();
            timeHandler.post(timeRunnable);
            setPlaybackState(PlaybackStateCompat.STATE_PLAYING);
            showNotification(true);
        }
    }

    private void setPlaybackState(int state) {
        PlaybackStateCompat playbackState = new PlaybackStateCompat.Builder()
                .setActions(
                        PlaybackStateCompat.ACTION_PLAY |
                                PlaybackStateCompat.ACTION_PAUSE |
                                PlaybackStateCompat.ACTION_SKIP_TO_NEXT |
                                PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS |
                                PlaybackStateCompat.ACTION_SEEK_TO
                )
                .setState(state, mediaPlayer != null ? mediaPlayer.getCurrentPosition() : 0, 1.0f)
                .build();

        mediaSession.setPlaybackState(playbackState);
    }

    private void showNotification(boolean isPlaying) {
        createNotificationChannel();

        Intent contentIntent = new Intent(this, PlayerActivity.class);
        PendingIntent contentPendingIntent = PendingIntent.getActivity(this, 0, contentIntent, PendingIntent.FLAG_IMMUTABLE);

        PendingIntent playPauseIntent = PendingIntent.getService(this, 1,
                new Intent(this, MusicService.class)
                        .setAction(isPlaying ? ACTION_PAUSE : ACTION_RESUME),
                PendingIntent.FLAG_IMMUTABLE);

        PendingIntent nextPendingIntent = PendingIntent.getService(this, 2,
                new Intent(this, MusicService.class).setAction(ACTION_NEXT),
                PendingIntent.FLAG_IMMUTABLE);

        PendingIntent prevPendingIntent = PendingIntent.getService(this, 3,
                new Intent(this, MusicService.class).setAction(ACTION_PREVIOUS),
                PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_music_note)
                .setContentTitle(currentTitle)
                .setContentText(currentArtist)
                .setContentIntent(contentPendingIntent)
                .addAction(R.drawable.ic_skip_previous, "Previous", prevPendingIntent)
                .addAction(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play,
                        isPlaying ? "Pause" : "Play", playPauseIntent)
                .addAction(R.drawable.ic_skip_next, "Next", nextPendingIntent)
                .setStyle(new MediaStyle()
                        .setMediaSession(mediaSession.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2))
                .setOngoing(isPlaying)
                .setPriority(NotificationCompat.PRIORITY_LOW);

        startForeground(1, builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Music Playback", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private final MediaSessionCompat.Callback mediaSessionCallback = new MediaSessionCompat.Callback() {
        @Override
        public void onPlay() {
            resume();
        }

        @Override
        public void onPause() {
            pause();
        }

        @Override
        public void onSkipToNext() {
            if (SongHolder.songList != null && SongHolder.currentIndex < SongHolder.songList.size() - 1) {
                if(isShuffle){
                    SongHolder.currentIndex = new java.util.Random().nextInt(SongHolder.songList.size());
                }else {
                    if (SongHolder.currentIndex < SongHolder.songList.size() -1){
                        SongHolder.currentIndex ++;
                    }else {
                        SongHolder.currentIndex = 0; // Loop back if needed
                    }
                }

                SongHolder.currentIndex++;
                Song song = SongHolder.songList.get(SongHolder.currentIndex);
                currentTitle = song.getTitle();
                currentArtist = song.getArtist();
                play(song.getUri());
            }

        }

        @Override
        public void onSkipToPrevious() {
            if (SongHolder.songList != null && SongHolder.currentIndex > 0) {
                if (isShuffle){
                    SongHolder.currentIndex = new java.util.Random().nextInt(SongHolder.songList.size());
                }else {
                    if (SongHolder.currentIndex > 0){
                        SongHolder.currentIndex --;
                    }else {
                        SongHolder.currentIndex = SongHolder.songList.size() -1; // Loop back
                    }
                }
                SongHolder.currentIndex--;
                Song song = SongHolder.songList.get(SongHolder.currentIndex);
                currentTitle = song.getTitle();
                currentArtist = song.getArtist();
                play(song.getUri());
            }
        }
    };

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            timeHandler.removeCallbacks(timeRunnable);
            mediaPlayer.release();
            mediaPlayer = null;
        }
        unregisterReceiver(seekReceiver);
    }
}
