package com.google.codelab.mlkit;

import android.annotation.SuppressLint;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import androidx.annotation.RequiresApi;

import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;

public class DatabaseHelper extends SQLiteOpenHelper {
    // Database instance
    private SQLiteDatabase db;

    // Keystore constants
    private static final String KEYSTORE_ALIAS = "biometric_hmac_key";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";

    private static final String DATABASE_NAME = "biometrics.db";
    private static final int DATABASE_VERSION = 1;

    public static final int SYNC_STATUS_FAILED = 1;
    public static final int UPDATE_STATUS_FAILED = 1;
    public static final int SYNC_STATUS_OK = 0;
    public static final int UPDATE_STATUS_OK = 0;



    // Database tables
    public static final String TABLE_FARMER = "farmer";
    public static final String TABLE_BUILDING = "building";
    public static final String TABLE_PARCEL = "parcel";

    // farmer columns
    public static final String C_FARMER_ID = "farmer_id";
    public static final String C_FARMER_FIRSTNAME = "farmer_firstname";
    public static final String C_FARMER_SURNAME = "farmer_surname";
    public static final String C_FARMER_PHOTO = "farmer_photo";
    public static final String C_FARMER_SEX = "farmer_sex";
    public static final String C_FARMER_AGE = "farmer_age";
    public static final String C_FARMER_HH = "farmer_hh";
    public static final String C_FARMER_CIN = "farmer_cin";
    public static final String C_FARMER_PRODUCTION = "farmer_production";
    public static final String C_FARMER_COMMERCE = "farmer_commerce";
    public static final String C_FARMER_TEL = "farmer_tel";
    public static final String C_FARMER_QUANT_VEC = "quantized_vector"; // base64
    public static final String C_FARMER_SHA = "biometric_sha"; // SHA-256 hex of quantized bytes
    public static final String C_FARMER_HMAC = "biometric_hmac"; // HMAC-SHA256 hex (keystore key)
    public static final String C_FARMER_ENUMERATOR = "farmer_enumerator";
    public static final String C_FARMER_CREATED_AT = "farmer_created_at";
    public static final String C_FARMER_UPDATED_AT = "farmer_updated_at";
    public static final String C_FARMER_SYNC_STATUS = "farmer_sync_status";
    public static final String C_FARMER_UPDATE_STATUS = "farmer_update_status";

    // building columns
    public static final String C_BUILDING_ID = "building_id";
    public static final String B_FARMER_ID = "farmer_id"; // foreign key to farmer.farmer_id
    public static final String C_BUILDING_TYPE = "building_type";
    public static final String C_BUILDING_LON = "building_lon";
    public static final String C_BUILDING_LAT = "building_lat";
    public static final String C_BUILDING_ACCURACY = "building_accuracy";
    public static final String C_BUILDING_ENUMERATOR = "building_enumerator";
    public static final String C_BUILDING_CREATED_AT = "building_created_at";
    public static final String C_BUILDING_UPDATED_AT = "building_updated_at";
    public static final String C_BUILDING_SYNC_STATUS = "building_sync_status";
    public static final String C_BUILDING_UPDATE_STATUS = "building_update_status";

    // parcel columns
    public static final String C_PARCEL_ID = "parcel_id";
    public static final String P_FARMER_ID = "farmer_id"; // foreign key to farmer.farmer_id
    public static final String C_PARCEL_LON = "parcel_lon";
    public static final String C_PARCEL_LAT = "parcel_lat";
    public static final String C_PARCEL_POLYGON = "parcel_polygon";
    public static final String C_PARCEL_AREA = "parcel_area";
    public static final String C_PARCEL_ACCURACY = "parcel_accuracy";
    public static final String C_PARCEL_ENUMERATOR = "parcel_enumerator";
    public static final String C_PARCEL_CREATED_AT = "parcel_created_at";
    public static final String C_PARCEL_UPDATED_AT = "parcel_updated_at";
    public static final String C_PARCEL_SYNC_STATUS = "parcel_sync_status";
    public static final String C_PARCEL_UPDATE_STATUS = "parcel_update_status";

    private static final String CREATE_TABLE_FARMER =
            "CREATE TABLE " + TABLE_FARMER + " (" +
                    C_FARMER_ID + " TEXT PRIMARY KEY NOT NULL, " +
                    C_FARMER_FIRSTNAME + " TEXT NOT NULL, " +
                    C_FARMER_SURNAME + " TEXT, " +
                    C_FARMER_PHOTO + " BLOB, " +
                    C_FARMER_SEX + " TEXT, " +
                    C_FARMER_AGE + " TEXT, " +
                    C_FARMER_HH + " TEXT, " +
                    C_FARMER_CIN + " TEXT, " +
                    C_FARMER_PRODUCTION+ " TEXT, " +
                    C_FARMER_COMMERCE + " TEXT, " +
                    C_FARMER_TEL + " TEXT, " +
                    C_FARMER_QUANT_VEC + " TEXT, " +
                    C_FARMER_SHA + " TEXT, " +
                    C_FARMER_HMAC + " TEXT, " +
                    C_FARMER_ENUMERATOR + " TEXT, " +
                    C_FARMER_CREATED_AT + " TEXT DEFAULT (datetime('now')), " +
                    C_FARMER_UPDATED_AT + " TEXT DEFAULT (datetime('now')), " +
                    C_FARMER_SYNC_STATUS + " INTEGER DEFAULT 0, " +
                    C_FARMER_UPDATE_STATUS + " INTEGER DEFAULT 0" +
                    ");";

    private static final String CREATE_TABLE_BUILDING =
            "CREATE TABLE " + TABLE_BUILDING + " (" +
                    C_BUILDING_ID + " TEXT PRIMARY KEY NOT NULL, " +
                    B_FARMER_ID + " TEXT NOT NULL, " +
                    C_BUILDING_TYPE + " TEXT, " +
                    C_BUILDING_LON + " TEXT, " +
                    C_BUILDING_LAT + " TEXT, " +
                    C_BUILDING_ACCURACY + " REAL, " +
                    C_BUILDING_ENUMERATOR + " TEXT, " +
                    C_BUILDING_CREATED_AT + " TEXT DEFAULT (datetime('now')), " +
                    C_BUILDING_UPDATED_AT + " TEXT DEFAULT (datetime('now')), " +
                    C_BUILDING_SYNC_STATUS + " INTEGER DEFAULT 0, " +
                    C_BUILDING_UPDATE_STATUS + " INTEGER DEFAULT 0, " +
                    "FOREIGN KEY(" + B_FARMER_ID + ") REFERENCES " + TABLE_FARMER + "(" + C_FARMER_ID + ") ON DELETE CASCADE" +
                    ");";

    private static final String CREATE_TABLE_PARCEL =
            "CREATE TABLE " + TABLE_PARCEL + " (" +
                    C_PARCEL_ID + " TEXT PRIMARY KEY NOT NULL, " +
                    P_FARMER_ID + " TEXT NOT NULL, " +
                    C_PARCEL_LON + " TEXT, " +
                    C_PARCEL_LAT + " TEXT, " +
                    C_PARCEL_POLYGON + " TEXT, " +
                    C_PARCEL_AREA + " REAL, " +
                    C_PARCEL_ACCURACY + " REAL, " +
                    C_PARCEL_ENUMERATOR + " TEXT, " +
                    C_PARCEL_CREATED_AT + " TEXT DEFAULT (datetime('now')), " +
                    C_PARCEL_UPDATED_AT + " TEXT DEFAULT (datetime('now')), " +
                    C_PARCEL_SYNC_STATUS + " INTEGER DEFAULT 0, " +
                    C_PARCEL_UPDATE_STATUS + " INTEGER DEFAULT 0, " +
                    "FOREIGN KEY(" + P_FARMER_ID + ") REFERENCES " + TABLE_FARMER + "(" + C_FARMER_ID + ") ON DELETE CASCADE" +
                    ");";

    // Indexes to speed up lookups by farmer_id
    private static final String CREATE_INDEX_BUILDING_BY_FARMER =
            "CREATE INDEX IF NOT EXISTS idx_building_farmer ON " + TABLE_BUILDING + " (" + B_FARMER_ID + ");";
    private static final String CREATE_INDEX_PARCEL_BY_FARMER =
            "CREATE INDEX IF NOT EXISTS idx_parcel_farmer ON " + TABLE_PARCEL + " (" + P_FARMER_ID + ");";

    private final Context context;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.context = context.getApplicationContext();
        db = getWritableDatabase();
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("create table tbl_user(email TEXT primary key, fullname TEXT,  group_user TEXT, password TEXT, register_signature blob, created_on TEXT, last_updated TEXT, isCurrentUser TEXT, isBilledUser TEXT, sync_status TEXT, update_status TEXT)");
        db.execSQL(CREATE_TABLE_FARMER);
        db.execSQL(CREATE_TABLE_BUILDING);
        db.execSQL(CREATE_TABLE_PARCEL);
        db.execSQL(CREATE_INDEX_BUILDING_BY_FARMER);
        db.execSQL(CREATE_INDEX_PARCEL_BY_FARMER);

        // ensure keystore HMAC key exists
        try {
            ensureHmacKey();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // drop & recreate (adjust migration logic as needed)
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PARCEL);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BUILDING);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FARMER);
        onCreate(db);
    }

    // Get first name by taking picture of the farmer. Returns null if not found.
    public String getNameByBiometric(String farmerId) {
        String name = null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_FARMER, new String[]{C_FARMER_FIRSTNAME},
                    C_FARMER_ID + "=?", new String[]{farmerId},
                    null, null, null);
            if (c != null && c.moveToFirst()) {
                name = c.getString(c.getColumnIndexOrThrow(C_FARMER_FIRSTNAME));
            }
        } finally {
            if (c != null) c.close();
            db.close();
        }
        return name;
    }

    // Delete farmer by id. Returns number of rows deleted.
    public int deleteFarmerById(String farmer_id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_FARMER, C_FARMER_ID + "=?", new String[]{farmer_id});
        db.close();
        return rows;
    }

    // Delete building by id. Returns number of rows deleted.
    public int deleteBuildingById(String building_id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_BUILDING, C_BUILDING_ID + "=?", new String[]{building_id});
        db.close();
        return rows;
    }

    // Delete building by id. Returns number of rows deleted.
    public int deleteParcelById(String parcel_id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_PARCEL, C_PARCEL_ID + "=?", new String[]{parcel_id});
        db.close();
        return rows;
    }

    // Update farmer fields selectively. Returns number of rows updated.
    public int updateFarmer(String farmer_id, String firstname, String surname, String sex, String age, String hh, String cin, String production, String commerce, String tel, String enumerator, String quantizedBase64, String shaHex, String hmacHex, String syncStatus, String updateStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (firstname != null) values.put(C_FARMER_FIRSTNAME, firstname);
        if (surname != null) values.put(C_FARMER_SURNAME, surname);
        if (sex != null) values.put(C_FARMER_SEX, sex);
        if (age != null) values.put(C_FARMER_AGE, age);
        if (hh != null) values.put(C_FARMER_HH, hh);
        if (cin != null) values.put(C_FARMER_CIN, cin);
        if (production != null) values.put(C_FARMER_PRODUCTION, production);
        if (commerce != null) values.put(C_FARMER_COMMERCE, commerce);
        if (tel != null) values.put(C_FARMER_TEL, tel);
        if (enumerator != null) values.put(C_FARMER_ENUMERATOR, enumerator);
        if (quantizedBase64 != null) values.put(C_FARMER_QUANT_VEC, quantizedBase64);
        if (shaHex != null) values.put(C_FARMER_SHA, shaHex);
        if (hmacHex != null) values.put(C_FARMER_HMAC, hmacHex);
        if (syncStatus != null) values.put(C_FARMER_SYNC_STATUS, syncStatus);
        if (updateStatus != null) values.put(C_FARMER_UPDATE_STATUS, updateStatus);
        // note: this stores the literal string "datetime('now')". If you want actual timestamp, set from app time or use execSQL.
        values.put(C_FARMER_UPDATED_AT, "datetime('now')");
        int rows = db.update(TABLE_FARMER, values, C_FARMER_ID + "=?", new String[]{farmer_id});
        db.close();
        return rows;
    }

    // Update building fields selectively. Returns number of rows updated.
    public int updateBuilding(String building_id, String f_id, String type, String b_lon, String b_lat, String b_accuracy, String enumerator) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (f_id != null) values.put(B_FARMER_ID, f_id);
        if (type != null) values.put(C_BUILDING_TYPE, type);
        if (b_lon != null) values.put(C_BUILDING_LON, b_lon);
        if (b_lat != null) values.put(C_BUILDING_LAT, b_lat);
        if (b_accuracy != null) {
            try {
                values.put(C_BUILDING_ACCURACY, Double.valueOf(b_accuracy));
            } catch (NumberFormatException e) {
                // ignore invalid numeric input
            }
        }
        if (enumerator != null) values.put(C_BUILDING_ENUMERATOR, enumerator);
        values.put(C_BUILDING_UPDATED_AT, "datetime('now')");
        int rows = db.update(TABLE_BUILDING, values, C_BUILDING_ID + "=?", new String[]{building_id});
        db.close();
        return rows;
    }

    public int updateParcel(String parcel_id, String f_id, String p_lon, String p_lat, String polygon, String area, String accuracy, String enumerator) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (f_id != null) values.put(P_FARMER_ID, f_id);
        if (p_lon != null) values.put(C_PARCEL_LON, p_lon);
        if (p_lat != null) values.put(C_PARCEL_LAT, p_lat);
        if (polygon != null) values.put(C_PARCEL_POLYGON, polygon);
        if (area != null) {
            try {
                values.put(C_PARCEL_AREA, Double.valueOf(area));
            } catch (NumberFormatException e) {
                // ignore invalid numeric input
            }
        }
        if (accuracy != null) {
            try {
                values.put(C_PARCEL_ACCURACY, Double.valueOf(accuracy));
            } catch (NumberFormatException e) {
                // ignore invalid numeric input
            }
        }
        if (enumerator != null) values.put(C_PARCEL_ENUMERATOR, enumerator);
        values.put(C_PARCEL_UPDATED_AT, "datetime('now')");
        int rows = db.update(TABLE_PARCEL, values, C_PARCEL_ID + "=?", new String[]{parcel_id});
        db.close();
        return rows;
    }

    // Inserts a building record. Provide building_id or generate externally.
    // Returns rowId or -1 on failure.
    public long insertBuilding(String buildingId, String farmerId, String type, String lon, String lat, Double accuracy, String enumerator) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (buildingId != null) values.put(C_BUILDING_ID, buildingId);
        values.put(B_FARMER_ID, farmerId);
        values.put(C_BUILDING_TYPE, type);
        values.put(C_BUILDING_LON, lon);
        values.put(C_BUILDING_LAT, lat);
        if (accuracy != null) values.put(C_BUILDING_ACCURACY, accuracy);
        values.put(C_BUILDING_ENUMERATOR, enumerator);
        values.put(C_BUILDING_SYNC_STATUS, SYNC_STATUS_OK);
        values.put(C_BUILDING_UPDATE_STATUS, UPDATE_STATUS_OK);
        long rowId = db.insert(TABLE_BUILDING, null, values);
        db.close();
        return rowId;
    }

    public void updateCurrentUser (String email) {
        SQLiteDatabase sqliteDB = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("isCurrentUser", "true");
        values.put("update_status", UPDATE_STATUS_FAILED);
        sqliteDB.update("tbl_user", values, "email=?", new String[] {email});
    }

    // User table
    public boolean updateuserdata (String email, String fullname, String group_user, String password, byte[] register_signature, String created_on, String last_updated, String sync_status, String update_status) {
        SQLiteDatabase sqliteDB = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("fullname", fullname);
        contentValues.put("group_user", group_user);
        contentValues.put("password", password);
        contentValues.put("register_signature", register_signature);
        contentValues.put("created_on", created_on);
        contentValues.put("last_updated", last_updated);
        contentValues.put("sync_status", sync_status);
        contentValues.put("update_status", update_status);
        Cursor cursor = sqliteDB.rawQuery("Select * from tbl_user where email=?", new String[] {email});

        if (cursor.getCount() > 0) {
            long results = sqliteDB.update("tbl_user", contentValues, "email=?", new String[] {email});
            if (results == -1) {
                return false;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }
    // User table
    public boolean insertuserdata (String email, String fullname, String group_user, String password, byte[] register_signature, String created_on, String last_updated, String isCurrentUser, String isBilledUser, String sync_status, String update_status) {
        SQLiteDatabase sqliteDB = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("email", email);
        contentValues.put("fullname", fullname);
        contentValues.put("group_user", group_user);
        contentValues.put("password", password);
        contentValues.put("register_signature", register_signature);
        contentValues.put("created_on", created_on);
        contentValues.put("last_updated", last_updated);
        contentValues.put("isCurrentUser", isCurrentUser);
        contentValues.put("isBilledUser", isBilledUser);
        contentValues.put("sync_status", sync_status);
        contentValues.put("update_status", update_status);
        long results = sqliteDB.insert("tbl_user", null, contentValues);
        if (results == -1) {
            return false;
        } else {
            return true;
        }
    }

    // User table
    public boolean loginuserdata (String email, String password) {
        try {
            SQLiteDatabase sqliteDB = this.getWritableDatabase();
            Cursor cursor = sqliteDB.rawQuery("Select * from tbl_user where email=? and password=?", new String[]{email, password});
            if (cursor.getCount() > 0) {
                return true;
            } else {
                return false;
            }
        } finally {}
    }

    @SuppressLint("Range")
    public String userEmail () {
        SQLiteDatabase sqliteDB = this.getWritableDatabase();
        Cursor cursor = sqliteDB.rawQuery("Select * from tbl_user where isCurrentUser = 'true' ", null);
        cursor.moveToFirst();
        String qryText = cursor.getString(cursor.getColumnIndex("email"));
        cursor.close();
        sqliteDB.close();
        return qryText;
    }
    @SuppressLint("Range")
    public String userFullname () {
        SQLiteDatabase sqliteDB = this.getWritableDatabase();
        Cursor cursor = sqliteDB.rawQuery("Select * from tbl_user where isCurrentUser = 'true' ", null);
        cursor.moveToFirst();
        String qryText = cursor.getString(cursor.getColumnIndex("fullname"));
        cursor.close();
        sqliteDB.close();
        return qryText;
    }

    public int nbParcel () {
        SQLiteDatabase sqliteDB = this.getReadableDatabase();
        Cursor cursor = sqliteDB.rawQuery("Select * from parcel", null);
        int count = cursor.getCount();
        cursor.close();
        return count;
    }
    public int nbBuilding () {
        SQLiteDatabase sqliteDB = this.getReadableDatabase();
        Cursor cursor = sqliteDB.rawQuery("Select * from building", null);
        int count = cursor.getCount();
        cursor.close();
        return count;
    }
    public int nbFarmer () {
        SQLiteDatabase sqliteDB = this.getReadableDatabase();
        Cursor cursor = sqliteDB.rawQuery("Select * from farmer", null);
        int count = cursor.getCount();
        cursor.close();
        return count;
    }

    public void reinitializeUser () {
        SQLiteDatabase sqliteDB = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("isCurrentUser", "false");
        sqliteDB.update("tbl_user", values, "isCurrentUser=?", new String[] {"true"});
    }

    // Inserts a parcel record. Provide parcel_id or generate externally.
    // Returns rowId or -1 on failure.
    public long insertParcel(String parcelId, String farmerId, String lon, String lat, String polygon, Double area, Double accuracy, String enumerator) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (parcelId != null) values.put(C_PARCEL_ID, parcelId);
        values.put(P_FARMER_ID, farmerId);
        values.put(C_PARCEL_LON, lon);
        values.put(C_PARCEL_LAT, lat);
        values.put(C_PARCEL_POLYGON, polygon);
        if (area != null) values.put(C_PARCEL_AREA, area);
        if (accuracy != null) values.put(C_PARCEL_ACCURACY, accuracy);
        values.put(C_PARCEL_ENUMERATOR, enumerator);
        values.put(C_PARCEL_SYNC_STATUS, SYNC_STATUS_OK);
        values.put(C_PARCEL_UPDATE_STATUS, UPDATE_STATUS_OK);
        long rowId = db.insert(TABLE_PARCEL, null, values);
        db.close();
        return rowId;
    }

    // Inserts a farmer record. Provide farmer_id or generate externally.
    // Returns 1 on success or -1 on failure (consistent with db.insert returning rowid not used for TEXT PK).
    public long insertFarmer(String farmerId, String firstname, String surname, byte[] photo, String sex,
                             String age, String hh, String cin, String production, String commerce, String tel,
                             String enumerator, String quantizedVectorBase64, String shaHex, String hmacHex, String syncStatus, String updateStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (farmerId != null) values.put(C_FARMER_ID, farmerId);
        values.put(C_FARMER_FIRSTNAME, firstname);
        values.put(C_FARMER_SURNAME, surname);
        values.put(C_FARMER_PHOTO, photo);
        values.put(C_FARMER_SEX, sex);
        values.put(C_FARMER_AGE, age);
        values.put(C_FARMER_HH, hh);
        values.put(C_FARMER_CIN, cin);
        values.put(C_FARMER_PRODUCTION, production);
        values.put(C_FARMER_COMMERCE, commerce);
        values.put(C_FARMER_TEL, tel);
        values.put(C_FARMER_ENUMERATOR, enumerator);
        values.put(C_FARMER_QUANT_VEC, quantizedVectorBase64);
        values.put(C_FARMER_SHA, shaHex);
        values.put(C_FARMER_HMAC, hmacHex);
        values.put(C_FARMER_SYNC_STATUS, syncStatus);
        values.put(C_FARMER_UPDATE_STATUS, updateStatus);
        long rowId = db.insert(TABLE_FARMER, null, values);
        db.close();
        return rowId;
    }

    // Convenience: compute SHA & HMAC from quantized bytes and insert using supplied farmerId (optional)
    @RequiresApi(api = Build.VERSION_CODES.M)
    public long insertFarmerWithQuantizedBytes(String farmerId, String firstname, String surname, byte[] photo, String sex, String age, String hh, String cin, String production, String commerce, String tel, String enumerator, byte[] quantizedBytes, String syncStatus, String updateStatus) {
        if (quantizedBytes == null) return -1;
        try {
            String base64 = Base64.encodeToString(quantizedBytes, Base64.NO_WRAP);
            String shaHex = computeSha256Hex(quantizedBytes);
            String hmacHex = computeHmacHex(quantizedBytes);
            return insertFarmer(farmerId, firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, base64, shaHex, hmacHex, syncStatus, updateStatus);
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    // Retrieve biometric HMAC hex by farmer id (or null)
    public String getHmacById(String id) {
        String hmac = null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_FARMER, new String[]{C_FARMER_HMAC},
                    C_FARMER_ID + "=?", new String[]{id},
                    null, null, null);
            if (c != null && c.moveToFirst()) {
                hmac = c.getString(c.getColumnIndexOrThrow(C_FARMER_HMAC));
            }
        } finally {
            if (c != null) c.close();
            db.close();
        }
        return hmac;
    }

    // Retrieve SHA hex by id
    public String getShaById(String id) {
        String sha = null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_FARMER, new String[]{C_FARMER_SHA},
                    C_FARMER_ID + "=?", new String[]{id},
                    null, null, null);
            if (c != null && c.moveToFirst()) {
                sha = c.getString(c.getColumnIndexOrThrow(C_FARMER_SHA));
            }
        } finally {
            if (c != null) c.close();
            db.close();
        }
        return sha;
    }

    // Retrieve quantized vector base64 by id
    public String getQuantizedBase64ById(String id) {
        String val = null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_FARMER, new String[]{C_FARMER_QUANT_VEC},
                    C_FARMER_ID + "=?", new String[]{id},
                    null, null, null);
            if (c != null && c.moveToFirst()) {
                val = c.getString(c.getColumnIndexOrThrow(C_FARMER_QUANT_VEC));
            }
        } finally {
            if (c != null) c.close();
            db.close();
        }
        return val;
    }

    // ------------------------
    // Crypto helpers
    // ------------------------

    // Ensure an HMAC key exists in AndroidKeyStore under KEYSTORE_ALIAS
    @RequiresApi(api = Build.VERSION_CODES.M)
    private void ensureHmacKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        if (ks.containsAlias(KEYSTORE_ALIAS)) {
            return; // key exists
        }
        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE);

        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_SIGN | KeyProperties.PURPOSE_VERIFY)
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setKeySize(256)
                .build();
        keyGenerator.init(spec);
        keyGenerator.generateKey();
    }

    // Return SecretKey from Keystore
    @RequiresApi(api = Build.VERSION_CODES.M)
    private SecretKey getKeystoreHmacKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        KeyStore.Entry entry = ks.getEntry(KEYSTORE_ALIAS, null);
        if (entry == null) {
            ensureHmacKey();
            entry = ks.getEntry(KEYSTORE_ALIAS, null);
            if (entry == null) throw new IllegalStateException("Failed to create keystore key");
        }
        KeyStore.SecretKeyEntry skEntry = (KeyStore.SecretKeyEntry) entry;
        return skEntry.getSecretKey();
    }

    // Compute HMAC-SHA256 hex for given data using keystore key
    @RequiresApi(api = Build.VERSION_CODES.M)
    public String computeHmacHex(byte[] data) throws Exception {
        if (data == null) return null;
        SecretKey key = getKeystoreHmacKey();
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(key);
        byte[] h = mac.doFinal(data);
        return bytesToHex(h);
    }

    // Compute SHA-256 hex
    public static String computeSha256Hex(byte[] data) throws NoSuchAlgorithmException {
        if (data == null) return null;
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(data);
        return bytesToHex(digest);
    }

    // Utility: bytes -> lowercase hex
    private static String bytesToHex(byte[] bytes) {
        if (bytes == null) return null;
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    // Sync data management
    // farmer table
    public void updateLocalDatabase(String farmer_id, String farmer_sync_status) {
        // Open database for writing
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put(C_FARMER_SYNC_STATUS, farmer_sync_status);
            String selection = C_FARMER_ID + " LIKE ?";
            String[] selection_args = {farmer_id};
            db.update(TABLE_FARMER,values,selection,selection_args);
        } finally {
            // Always close the database to prevent leaks
            db.close();
        }
    }
    public void updateLocalDatabaseU(String farmer_id, String farmer_update_status) {
        // Open database for writing
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put(C_FARMER_UPDATE_STATUS, farmer_update_status);
            String selection = C_FARMER_ID +" LIKE ?";
            String[] selection_args = {farmer_id};
            db.update(TABLE_FARMER,values,selection,selection_args);
        } finally {
            // Always close the database to prevent leaks
            db.close();
        }
    }

    // parcel table
    public void updateLocalDatabase1(String parcel_id, String parcel_sync_status) {
        // Open database for writing
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put(C_PARCEL_SYNC_STATUS, parcel_sync_status);
            String selection = C_PARCEL_ID +" LIKE ?";
            String[] selection_args = {parcel_id};
            db.update(TABLE_PARCEL,values,selection,selection_args);
        } finally {
            // Always close the database to prevent leaks
            db.close();
        }
    }
    public void updateLocalDatabase1U(String parcel_id, String parcel_update_status) {
        // Open database for writing
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put(C_PARCEL_UPDATE_STATUS, parcel_update_status);
            String selection = C_PARCEL_ID +" LIKE ?";
            String[] selection_args = {parcel_id};
            db.update(TABLE_PARCEL,values,selection,selection_args);
        } finally {
            // Always close the database to prevent leaks
            db.close();
        }
    }

    // Building table
    public void updateLocalDatabase2(String building_id, String building_sync_status) {
        // Open database for writing
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put(C_BUILDING_SYNC_STATUS, building_sync_status);
            String selection = C_BUILDING_ID +" LIKE ?";
            String[] selection_args = {building_id};
            db.update(TABLE_BUILDING,values,selection,selection_args);
        } finally {
            // Always close the database to prevent leaks
            db.close();
        }
    }
    public void updateLocalDatabase2U(String building_id, String building_update_status) {
        // Open database for writing
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put(C_BUILDING_UPDATE_STATUS, building_update_status);
            String selection = C_BUILDING_ID +" LIKE ?";
            String[] selection_args = {building_id};
            db.update(TABLE_BUILDING,values,selection,selection_args);
        } finally {
            // Always close the database to prevent leaks
            db.close();
        }
    }

    // User table
    public void updateLocalDatabase3(String email, String sync_status) {
        // Open database for writing
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("sync_status", sync_status);
            String selection = "email LIKE ?";
            String[] selection_args = {email};
            db.update("tbl_user",values,selection,selection_args);
        } finally {
            // Always close the database to prevent leaks
            db.close();
        }
    }
    public void updateLocalDatabase3U(String email, String update_status) {
        // Open database for writing
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("update_status", update_status);
            String selection = "email LIKE ?";
            String[] selection_args = { email };
            db.update("tbl_user", values, selection, selection_args);
        } finally {
            // Always close the database to prevent leaks
            db.close();
        }
    }
}
