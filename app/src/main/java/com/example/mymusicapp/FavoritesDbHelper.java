package com.example.mymusicapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.mymusicapp.models.Song;

public class FavoritesDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "favorites.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_FAVORITES = "favorites";
    public static final String COLUMN_URI = "uri";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_ARTIST = "artist";
    public static final String COLUMN_DURATION = "duration";
    public static final String COLUMN_IS_FAVORITE = "is_favorite";

    private static final String SQL_CREATE_TABLE =
            "CREATE TABLE " + TABLE_FAVORITES + " (" +
                    COLUMN_URI + " TEXT PRIMARY KEY," +
                    COLUMN_TITLE + " TEXT NOT NULL," +
                    COLUMN_ARTIST + " TEXT," +
                    COLUMN_DURATION + " INTEGER," +
                    COLUMN_IS_FAVORITE + " INTEGER DEFAULT 0)";

    public FavoritesDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FAVORITES);
        onCreate(db);
    }

    /** Add or update favorite status */
    public void setFavoriteStatus(Song song, boolean isFavorite) {
        if (song == null || song.getUri() == null) return;

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_URI, song.getUri());
        values.put(COLUMN_TITLE, song.getTitle() != null ? song.getTitle() : "Unknown");
        values.put(COLUMN_ARTIST, song.getArtist() != null ? song.getArtist() : "Unknown");
        values.put(COLUMN_DURATION, song.getDuration());
        values.put(COLUMN_IS_FAVORITE, isFavorite ? 1 : 0);

        db.insertWithOnConflict(TABLE_FAVORITES, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        db.close();
    }

    /** Check if a song is favorite */
    public boolean isFavorite(String uri) {
        if (uri == null) return false;

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_FAVORITES, new String[]{COLUMN_IS_FAVORITE},
                COLUMN_URI + " = ?", new String[]{uri}, null, null, null);

        boolean result = false;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                result = cursor.getInt(0) == 1;
            }
            cursor.close();
        }
        db.close();
        return result;
    }

    /** Get all favorite songs */
    public Cursor getAllFavorites() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_FAVORITES,
                new String[]{COLUMN_URI, COLUMN_TITLE, COLUMN_ARTIST, COLUMN_DURATION},
                COLUMN_IS_FAVORITE + " = 1", null, null, null, COLUMN_TITLE + " ASC");
    }

    /** Remove a song from favorites */
    public void removeFavorite(String uri) {
        if (uri == null) return;

        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_FAVORITES, COLUMN_URI + " = ?", new String[]{uri});
        db.close();
    }
}
