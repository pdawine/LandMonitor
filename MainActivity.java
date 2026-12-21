package com.google.codelab.mlkit;

import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_OK;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_OK;
import static com.google.codelab.mlkit.urlHelper.URL_USER;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.sqlite.SQLiteDatabase;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telephony.PhoneStateListener;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.util.Base64;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    private static final int REQ_PERMISSIONS = 1001;

    // Thresholds to monitor network quality(tweak to taste)
    private static final int BANDWIDTH_KBPS_THRESHOLD = 150; // very low bandwidth
    private static final int WIFI_RSSI_THRESHOLD = -80; // poor Wi‑Fi RSSI (dBm)
    private static final int MOBILE_DBM_THRESHOLD = -110; // poor mobile dBm

    // UI Elements
    private TextView register;
    private EditText emailEditText;
    private EditText passwordEditText;
    private Button signInButton;
    private TextView forgotPassword;
    private TextView changeLangBtn;
    private ProgressBar progressBar;
    private ImageView btnCloud;
    Context context;

    // Firebase Auth
    private FirebaseAuth auth;
    // Database Helper
    private DatabaseHelper dbHelper;

    // Network monitoring
    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private TelephonyManager telephonyManager;
    private PhoneStateListener phoneStateListener;
    private WifiManager wifiManager;
    private Handler wifiHandler;
    private Runnable wifiPollRunnable;

    // State
    private volatile int currentDownKbps = -1;
    private volatile int currentWifiRssi = Integer.MIN_VALUE;
    private volatile int currentMobileDbm = Integer.MIN_VALUE;
    private volatile boolean networkAvailable = false;

    @RequiresApi(api = Build.VERSION_CODES.N)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        loadLocate();
        setContentView(R.layout.activity_main);

        // Initialize Firebase Auth
        auth = FirebaseAuth.getInstance();
        dbHelper = new DatabaseHelper(this);

        // Initialize UI elements
        register = findViewById(R.id.register);
        emailEditText = findViewById(R.id.email);
        passwordEditText = findViewById(R.id.password);
        signInButton = findViewById(R.id.signIn);
        forgotPassword = findViewById(R.id.forgotPassword);
        changeLangBtn = findViewById(R.id.mChangeLang);
        progressBar = findViewById(R.id.progressBar);
        btnCloud = findViewById(R.id.btnCloud);

        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        telephonyManager = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);

        // Request runtime permissions then start monitoring
        ensurePermissionsThenStartMonitoring();

        // Set click listeners
        signInButton.setOnClickListener(this);
        register.setOnClickListener(this);
        forgotPassword.setOnClickListener(this);

        changeLangBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showChangeLangDialog();
            }
        });
        btnCloud.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ConnectivityManager manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkInfo networkInfo = manager.getActiveNetworkInfo();
                if(networkInfo != null && networkInfo.isConnected()){
                    AddUser();
                } else {
                    Toast.makeText(MainActivity.this, R.string.check_your_internet_connection,
                            Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    private void ensurePermissionsThenStartMonitoring() {
        String[] perms = new String[]{
                android.Manifest.permission.ACCESS_FINE_LOCATION, // required for Wi‑Fi RSSI on modern Android
                android.Manifest.permission.READ_PHONE_STATE, // READ_PHONE_STATE is optional; signal strength listener may work without it on many devices.
                android.Manifest.permission.READ_PHONE_STATE
        };

        boolean needRequest = false;
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                needRequest = true;
                break;
            }
        }

        if (needRequest) {
            ActivityCompat.requestPermissions(this, perms, REQ_PERMISSIONS);
        } else {
            startNetworkMonitoring();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == REQ_PERMISSIONS) {
            // proceed even if some denied; monitoring will degrade gracefully
            startNetworkMonitoring();
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    private void startNetworkMonitoring() {
        // NetworkCallback monitors capabilities & bandwidth
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                networkAvailable = true;
                checkNetworkQuality(network);
            }

            @Override
            public void onCapabilitiesChanged(@NonNull Network network,
                                              @NonNull NetworkCapabilities networkCapabilities) {
                checkNetworkQuality(network);
            }

            @Override
            public void onLost(@NonNull Network network) {
                networkAvailable = false;
                runOnUiThread(() -> Toast.makeText(MainActivity.this, R.string.network_lost, Toast.LENGTH_SHORT).show());
            }
        };

        if (connectivityManager != null) {
            try {
                connectivityManager.registerDefaultNetworkCallback(networkCallback);
            } catch (SecurityException | UnsupportedOperationException ignored) {
                // fallback for older devices
                // you may register using NetworkRequest on older APIs if needed
            }
        }

        // PhoneStateListener for mobile signal strength
        phoneStateListener = new PhoneStateListener() {
            @Override
            public void onSignalStrengthsChanged(@NonNull SignalStrength signalStrength) {
                super.onSignalStrengthsChanged(signalStrength);
                int dbm = parseMobileDbm(signalStrength);
                if (dbm != Integer.MAX_VALUE) {
                    currentMobileDbm = dbm;
                    if (dbm <= MOBILE_DBM_THRESHOLD) {
                        runOnUiThread(() -> Toast.makeText(MainActivity.this,
                                getResources().getString(R.string.mobile_signal_is_weak) + dbm + " " + getResources().getString(R.string.dbm), Toast.LENGTH_LONG).show());
                    }
                }
            }
        };

        try {
            if (telephonyManager != null) {
                telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS);
            }
        } catch (SecurityException ignored) {
            // missing READ_PHONE_STATE - continue without mobile signal detail
        }

        // Wi‑Fi RSSI polling (periodic)
        wifiHandler = new Handler(Looper.getMainLooper());
        wifiPollRunnable = new Runnable() {
            @Override
            public void run() {
                try {
                    WifiInfo info = wifiManager != null ? wifiManager.getConnectionInfo() : null;
                    if (info != null && info.getNetworkId() != -1) {
                        int rssi = info.getRssi();
                        currentWifiRssi = rssi;
                        if (rssi <= WIFI_RSSI_THRESHOLD) {
                            Toast.makeText(MainActivity.this,
                                    getResources().getString(R.string.wifi_signal_is_weak) + " " + rssi + " " + getResources().getString(R.string.dbm), Toast.LENGTH_SHORT).show();
                        }
                    }
                } catch (SecurityException e) {
                    // might require ACCESS_FINE_LOCATION
                } finally {
                    wifiHandler.postDelayed(this, 10_000);
                }
            }
        };
        wifiHandler.post(wifiPollRunnable);
    }

    private void stopNetworkMonitoring() {
        if (connectivityManager != null && networkCallback != null) {
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback);
            } catch (Exception ignored) {
            }
        }
        if (telephonyManager != null && phoneStateListener != null) {
            telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_NONE);
        }
        if (wifiHandler != null && wifiPollRunnable != null) {
            wifiHandler.removeCallbacks(wifiPollRunnable);
        }
    }

    private void checkNetworkQuality(Network network) {
        if (connectivityManager == null) return;
        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(network);
        if (caps == null) return;

        int downKbps = -1;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (caps != null) {
                    downKbps = caps.getLinkDownstreamBandwidthKbps();
                }
            }
        } catch (Exception ignored) {
        }
        currentDownKbps = downKbps;

        // Notify user if low bandwidth
        if (downKbps >= 0 && downKbps <= BANDWIDTH_KBPS_THRESHOLD) {
            int finalDownKbps = downKbps;
            runOnUiThread(() -> Toast.makeText(MainActivity.this,
                    getResources().getString(R.string.network_bandwith_is_low) + " " + finalDownKbps + " " + getResources().getString(R.string.kpbs), Toast.LENGTH_LONG).show());
        }
    }

    private int parseMobileDbm(SignalStrength ss) {
        try {
            if (ss == null) return Integer.MAX_VALUE;
            // GSM: asu -> dBm = -113 + 2*asu
            if (ss.isGsm()) {
                int asu = ss.getGsmSignalStrength();
                if (asu == 99) return Integer.MAX_VALUE;
                return -113 + 2 * asu;
            } else {
                // For CDMA, attempt reflection or use available getters (best-effort)
                // Fallback to Integer.MAX_VALUE if unavailable
                return Integer.MAX_VALUE;
            }
        } catch (Exception e) {
            return Integer.MAX_VALUE;
        }
    }

    private void attemptSignIn() {
        final String email = emailEditText.getText().toString().trim();
        final String password = passwordEditText.getText().toString();

        // Basic local validation
        if (email.isEmpty()) {
            emailEditText.setError(getResources().getString(R.string.email_is_required));
            emailEditText.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            passwordEditText.setError(getResources().getString(R.string.password_is_required));
            passwordEditText.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError(getResources().getString(R.string.valid_email_address));
            emailEditText.requestFocus();
            return;
        }
        if (password.length() < 6) {
            passwordEditText.setError(getResources().getString(R.string.password_length));
            passwordEditText.requestFocus();
            return;
        }

        // Evaluate current network quality and decide whether to block
        boolean blockDueToBandwidth = false;
        String reason = null;

        if (!networkAvailable) {
            // No network -> fall back to local DB check as before
            blockDueToBandwidth = false; // allow fallback behavior
        } else {
            // If we have a measured downstream Kbps and it's below threshold, block
            if (currentDownKbps >= 0 && currentDownKbps <= BANDWIDTH_KBPS_THRESHOLD) {
                blockDueToBandwidth = true;
                reason = getResources().getString(R.string.network_bandwith_is_too_low) + currentDownKbps + " " + getResources().getString(R.string.kbs_try_again_on_a_stronger_connection);
            } else {
                // check radio RSSI heuristics
                if (currentWifiRssi != Integer.MIN_VALUE && currentWifiRssi <= WIFI_RSSI_THRESHOLD) {
                    blockDueToBandwidth = true;
                    reason = getResources().getString(R.string.wifi_signal_is_weak) + " " + currentWifiRssi + " " + getResources().getString(R.string.dbm_try_moving_closer_to_ap);
                } else if (currentMobileDbm != Integer.MIN_VALUE && currentMobileDbm <= MOBILE_DBM_THRESHOLD) {
                    blockDueToBandwidth = true;
                    reason = getResources().getString(R.string.mobile_signal_is_poor) + currentMobileDbm + " " + getResources().getString(R.string.dbm_try_a_better_coverage_area);
                }
            }
        }

        if (blockDueToBandwidth) {
            // Show dialog to user offering to proceed anyway or cancel
            new AlertDialog.Builder(this)
                    .setTitle(R.string.poor_network_quality)
                    .setMessage(reason + "\n\n" + getResources().getString(R.string.do_you_want_to_attempt_sign_in_anyway))
                    .setPositiveButton(R.string.attempt, (dialog, which) -> performFirebaseSignIn(email, password))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return;
        }

        // If network not available, fall back to DB local login flow like your original code
        if (!networkAvailable) {
            progressBar.setVisibility(View.GONE);
            boolean checkUser = dbHelper.loginuserdata(email, password);
            if (checkUser) {
                dbHelper.updateCurrentUser(email);
                startActivity(new Intent(MainActivity.this, AboutUs.class));
                progressBar.setVisibility(View.GONE);
            } else {
                Toast.makeText(MainActivity.this, R.string.check_your_internet_connection, Toast.LENGTH_LONG).show();
                progressBar.setVisibility(View.GONE);
            }
            return;
        }

        // Otherwise proceed to Firebase sign in
        performFirebaseSignIn(email, password);
    }

    private void performFirebaseSignIn(String email, String password) {
        progressBar.setVisibility(View.VISIBLE);
        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        progressBar.setVisibility(View.GONE);
                        if (task.isSuccessful()) {
                            FirebaseUser user = auth.getCurrentUser();
                            if (user != null && user.isEmailVerified()) {
                                try {
                                    dbHelper.updateCurrentUser(email);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                                startActivity(new Intent(MainActivity.this, AboutUs.class));
                                finish();
                            } else if (user != null) {
                                user.sendEmailVerification();
                                Toast.makeText(MainActivity.this, R.string.email_sent, Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(MainActivity.this, R.string.check_your_internet_connection, Toast.LENGTH_LONG).show();
                            }
                        } else {
                            // sign in failed - attempt fallback if offline or show message
                            NetworkInfo ni = null;
                            try {
                                ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
                                ni = cm != null ? cm.getActiveNetworkInfo() : null;
                            } catch (SecurityException ignored) {}

                            if (ni != null && ni.isConnected()) {
                                Toast.makeText(MainActivity.this, R.string.failed_to_connect_to_server, Toast.LENGTH_LONG).show();
                            } else {
                                boolean checkUser = dbHelper.loginuserdata(email, password);
                                if (checkUser) {
                                    dbHelper.updateCurrentUser(email);
                                    startActivity(new Intent(MainActivity.this, AboutUs.class));
                                } else {
                                    Toast.makeText(MainActivity.this, R.string.login_failed, Toast.LENGTH_LONG).show();
                                }
                            }
                        }
                    }
                });
    }

    private void AddUser() {
        progressBar.setVisibility(View.VISIBLE);
        StringRequest stringRequest = new StringRequest(Request.Method.GET, URL_USER,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        try {
                            //converting the string to json array object
                            JSONArray array = new JSONArray(response);

                            //traversing through all the object
                            for (int i = 0; i < array.length(); i++) {

                                //getting category object from json array
                                JSONObject user = array.getJSONObject(i);

                                // adding category to category list
                                final String email = user.getString("email");
                                final String fullname = user.getString("fullname");
                                final String group_user = user.getString("group_user");
                                final String password = user.getString("password");
                                byte[] register_signature = Base64.decode(user.getString("register_signature"), Base64.DEFAULT);
                                final String created_on = user.getString("created_on");
                                final String last_updated = user.getString("last_updated");
                                final String isCurrentUser = user.getString("isCurrentUser");
                                final String isBilledUser = user.getString("isBilledUser");

                                SQLiteDatabase db = dbHelper.getWritableDatabase();

                                ContentValues newValues = new ContentValues();

                                newValues.put("email", email);
                                newValues.put("fullname", fullname);
                                newValues.put("group_user", group_user);
                                newValues.put("password", password);
                                newValues.put("register_signature", register_signature);
                                newValues.put("created_on", created_on);
                                newValues.put("last_updated", last_updated);
                                newValues.put("isCurrentUser", isCurrentUser);
                                newValues.put("isBilledUser", isBilledUser);
                                newValues.put("sync_status", "" + SYNC_STATUS_OK);
                                newValues.put("update_status", "" + UPDATE_STATUS_OK);

                                long res = db.insertWithOnConflict("tbl_user", null, newValues, SQLiteDatabase.CONFLICT_REPLACE);
                                if (res > 0) {
                                    Toast.makeText(MainActivity.this, R.string.data_are_synced, Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(MainActivity.this, R.string.failed_to_sync_data, Toast.LENGTH_SHORT).show();
                                }
                                db.close();
                            }
                            progressBar.setVisibility(View.GONE);
                        } catch (JSONException e) {
                            e.printStackTrace();
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Toast.makeText(MainActivity.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                    }
                });
        //adding our string request to queue
        Volley.newRequestQueue(this).add(stringRequest);
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.register) {
            startActivity(new Intent(this, RegisterUser.class));
        } else if (id == R.id.signIn) {
            try{
                dbHelper.reinitializeUser();
            } catch (Exception e) {
                e.printStackTrace();
            }
            attemptSignIn();
        } else if (id == R.id.forgotPassword) {
            startActivity(new Intent(this, ForgotPassword.class));
        }
    }

    private void showChangeLangDialog() {
        final String[] languages = {
                getResources().getString(R.string.french),
                getResources().getString(R.string.creole),
                getResources().getString(R.string.spanish),
                getResources().getString(R.string.german),
                getResources().getString(R.string.english)
        };
        final String[] languageCodes = {"fr", "ht", "es", "de", "en"};

        new AlertDialog.Builder(this)
                .setTitle(R.string.choose_language)
                .setSingleChoiceItems(languages, -1, (dialog, which) -> {
                    setLocate(languageCodes[which]);
                    recreate();
                    dialog.dismiss();
                })
                .show();
    }

    private void setLocate(String languageCode) {
        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);
        Configuration config = new Configuration();
        config.setLocale(locale);
        getResources().updateConfiguration(config, getResources().getDisplayMetrics());

        SharedPreferences prefs = getSharedPreferences("Settings", Context.MODE_PRIVATE);
        prefs.edit().putString("My_Lang", languageCode).apply();
    }

    private void loadLocate() {
        SharedPreferences prefs = getSharedPreferences("Settings", Context.MODE_PRIVATE);
        String languageCode = prefs.getString("My_Lang", "");
        if (!languageCode.isEmpty()) {
            setLocate(languageCode);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopNetworkMonitoring();
    }
}