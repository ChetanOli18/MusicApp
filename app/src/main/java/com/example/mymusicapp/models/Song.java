package com.example.mymusicapp.models;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;

public class Song implements Parcelable {
    private String title;
    private String artist;
    private String uri;
    private long duration;

    public Song(String title, String artist, String uri, long duration) {
        this.title = title;
        this.artist = artist;
        this.uri = uri;
        this.duration = duration;
    }

    protected Song(Parcel in) {
        title = in.readString();
        artist = in.readString();
        uri = in.readString();
        duration = in.readLong();
    }

    public static final Creator<Song> CREATOR = new Creator<Song>() {
        @Override
        public Song createFromParcel(Parcel in) {
            return new Song(in);
        }

        @Override
        public Song[] newArray(int size) {
            return new Song[size];
        }
    };

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(title);
        dest.writeString(artist);
        dest.writeString(uri);
        dest.writeLong(duration);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public String getTitle() {
        return title;
    }

    public String getArtist() {
        return artist;
    }

    public String getUri() {
        return uri;
    }

    public long getDuration() {
        return duration;
    }

    // ✅ Convenient method for MediaPlayer and Notification usage
    public Uri getUriAsUri() {
        return Uri.parse(uri);
    }
}
