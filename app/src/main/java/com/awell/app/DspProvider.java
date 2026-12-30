package com.awell.app;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;

import com.awell.app.model.ApsData;
import com.awell.app.utils.ApsStation;
import com.awell.app.utils.LogUtil;

public class DspProvider extends ContentProvider {

    private SQLiteDatabase mSqlDb = null;
    private DatabaseHelper mDbHelper = null;

    private static final String DATABASE_NAME = "awellAutoDsp.db";

    private static final int DATABASE_VERSION = 2;

    // 新增的扩展频段列默认使用 0dB 对应的进度值，避免旧数据升级/切换皮肤后出现整段最低增益
    private static final int DEFAULT_BAND_GAIN = ApsData.DEFAULT_BAND_GAIN;

    private static final String TABLE_NAME_APS = "station_aps";
    private static final String TABLE_NAME_SOUND = "station_sound";

    private static final int STATION_APS = 1;
    private static final int STATION_SOUND = 2;

    private static final UriMatcher URI_MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        URI_MATCHER.addURI(ApsStation.AUTHORITY, ApsStation.APS, STATION_APS);
        URI_MATCHER.addURI(ApsStation.AUTHORITY, ApsStation.SOUND, STATION_SOUND);
    }

    /**
     * Helper to operate database
     */
    private static class DatabaseHelper extends SQLiteOpenHelper {

        /**
         * initial database name and database version
         *
         * @param context application context
         */
        DatabaseHelper(Context context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
        }

        /**
         * Create database table
         *
         * @param db The database
         */
        @Override
        public void onCreate(SQLiteDatabase db) {
            // Create the table
            LogUtil.d("onCreate, create the database");
            db.execSQL("CREATE TABLE " + TABLE_NAME_APS + "(" + setColumn() + ")");

            db.execSQL("CREATE TABLE " + TABLE_NAME_SOUND + "("
                    + ApsStation.Station._ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + ApsStation.Station.APS_NAME + " INTEGER UNIQUE,"
                    + ApsStation.Station.APS_SOUND_L + " INTEGER DEFAULT 0,"
                    + ApsStation.Station.APS_SOUND_T + " INTEGER DEFAULT 0,"
                    + ApsStation.Station.APS_SOUND_R + " INTEGER DEFAULT 20,"
                    + ApsStation.Station.APS_SOUND_B + " INTEGER DEFAULT 20"
                    + ");"
            );
        }

        public StringBuilder setColumn() {
            StringBuilder sb = new StringBuilder();
            sb.append(ApsStation.Station._ID + " INTEGER PRIMARY KEY AUTOINCREMENT,");
            sb.append(ApsStation.Station.APS_NAME + " INTEGER UNIQUE");
            // 数据库固定按最大段数建列（c50 为 32 段），切换皮肤时无需重建表
            for (int i = 0; i < getBandColumnCount(); i++) {
                sb.append("," + ApsStation.Station.APS_SEEK + i + " INTEGER DEFAULT " + DEFAULT_BAND_GAIN);
            }
            return sb;
        }

        private int getBandColumnCount() {
            ApsData apsData = ApsData.getInstance();
            return Math.max(apsData.getApsFreq().length, apsData.c50ApsFreq.length);
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            LogUtil.i("onUpgrade, upgrading database from version " + oldVersion + " to "
                    + newVersion);
            if (oldVersion < 2) {
                // 旧版本只有 12 段，保留原有数据并把后续段数列补齐
                int existingCount = 0;
                boolean tableExists = false;
                try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + TABLE_NAME_APS + ")", null)) {
                    tableExists = cursor.getCount() > 0;
                    int nameIndex = cursor.getColumnIndex("name");
                    while (nameIndex >= 0 && cursor.moveToNext()) {
                        String name = cursor.getString(nameIndex);
                        String prefix = ApsStation.Station.APS_SEEK;
                        if (name != null && name.startsWith(prefix)) {
                            try {
                                int index = Integer.parseInt(name.substring(prefix.length()));
                                if (index >= existingCount) {
                                    existingCount = index + 1;
                                }
                            } catch (NumberFormatException ignored) {
                            }
                        }
                    }
                }
                if (!tableExists) {
                    // 表缺失（例如上次升级中途失败），直接按最新结构重建，避免 ALTER 不存在的表崩溃
                    LogUtil.e("onUpgrade: " + TABLE_NAME_APS + " not found, recreate tables");
                    onCreate(db);
                    return;
                }
                for (int i = existingCount; i < getBandColumnCount(); i++) {
                    db.execSQL("ALTER TABLE " + TABLE_NAME_APS + " ADD COLUMN "
                            + ApsStation.Station.APS_SEEK + i + " INTEGER DEFAULT " + DEFAULT_BAND_GAIN);
                }
            }
        }
    }

    @Override
    public boolean onCreate() {
        mDbHelper = new DatabaseHelper(getContext());
        return (null == mDbHelper) ? false : true;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        int rows = 0;
        mSqlDb = mDbHelper.getWritableDatabase();
        switch (URI_MATCHER.match(uri)) {
            case STATION_APS:
                rows = mSqlDb.delete(TABLE_NAME_APS, selection, selectionArgs);
                break;
            case STATION_SOUND:
                rows = mSqlDb.delete(TABLE_NAME_SOUND, selection, selectionArgs);
                break;
            default:
                LogUtil.e("delete, unkown URI to delete: " + uri);
                break;
        }
        getContext().getContentResolver().notifyChange(uri, null);
        return rows;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        Uri rowUri = null, apsUri = null;
        long rowId = 0;
        mSqlDb = mDbHelper.getWritableDatabase();
        ContentValues v = new ContentValues(values);
        switch (URI_MATCHER.match(uri)) {
            case STATION_APS:
                rowId = mSqlDb.insert(TABLE_NAME_APS, null, v);
                apsUri = ApsStation.Station.CONTENT_URI_APS;
                break;
            case STATION_SOUND:
                rowId = mSqlDb.insert(TABLE_NAME_SOUND, null, v);
                apsUri = ApsStation.Station.CONTENT_URI_SOUND;
                break;
            default:
                LogUtil.e("delete, unkown URI to delete: " + uri);
                return rowUri;
        }
        if (rowId <= 0) {
            LogUtil.e("insert, failed to insert row into " + uri);
        }
        rowUri = ContentUris.appendId(apsUri.buildUpon(), rowId).build();
        getContext().getContentResolver().notifyChange(rowUri, null);
        return rowUri;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs,
                        String sortOrder) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        SQLiteDatabase db = mDbHelper.getReadableDatabase();
        Cursor c = null;
        switch (URI_MATCHER.match(uri)) {
            case STATION_APS:
                qb.setTables(TABLE_NAME_APS);
                break;
            case STATION_SOUND:
                qb.setTables(TABLE_NAME_SOUND);
                break;
            default:
                LogUtil.e("delete, unkown URI to delete: " + uri);
                return c;
        }
        c = qb.query(db, projection, selection, selectionArgs, null, null, sortOrder);
        if (null != c) {
            c.setNotificationUri(getContext().getContentResolver(), uri);
        }
        return c;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        int rows = 0;
        mSqlDb = mDbHelper.getWritableDatabase();
        switch (URI_MATCHER.match(uri)) {
            case STATION_APS:
                rows = mSqlDb.update(TABLE_NAME_APS, values, selection, selectionArgs);
                break;
            case STATION_SOUND:
                rows = mSqlDb.update(TABLE_NAME_SOUND, values, selection, selectionArgs);
                break;
            default:
                LogUtil.e("update, unkown URI to update: " + uri);
                break;
        }
        getContext().getContentResolver().notifyChange(uri, null);
        return rows;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }
}
