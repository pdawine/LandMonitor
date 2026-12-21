package com.google.codelab.mlkit;

import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_OK;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_OK;
import static com.google.codelab.mlkit.urlHelper.SIGN_URL;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.KeyguardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.hardware.fingerprint.FingerprintManager;
import android.os.Build;
import android.os.Bundle;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.github.gcacace.signaturepad.views.SignaturePad;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

public class RegisterUser extends AppCompatActivity implements View.OnClickListener {
    private TextView  userAccount;
    private EditText editTextFullName, editTextGroup, editTextEmail, editTextPassword;
    private ProgressBar progressBar;
    private Button registerUser, mClearButton;
    private DatabaseHelper sqliteDB;
    private ImageView banner;
    private SignaturePad signaturePad;
    private FirebaseAuth mAuth;

    private KeyStore keyStore;
    // Defining variable for storing
    // key in android keystore container
    private static final String KEY_NAME = "GEEKSFORGEEKS";
    private Cipher cipher;

    private String email, password, fullname, group_user, signature, created_on, last_updated, isCurrentUser, isBilledUser, sync_status, update_status;
    private byte[] register_signature;

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register_user);

        // Initializing KeyguardManager and FingerprintManager
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        FingerprintManager fingerprintManager = (FingerprintManager) getSystemService(FINGERPRINT_SERVICE);

        mAuth = FirebaseAuth.getInstance();
        banner = (ImageView) findViewById(R.id.banner);
        banner.setOnClickListener(this);

        registerUser = (Button) findViewById(R.id.registerUser);
        mClearButton = (Button) findViewById(R.id.mClearButton);
        registerUser.setOnClickListener(this);

        userAccount = (TextView) findViewById(R.id.userAccount);
        userAccount.setOnClickListener(this);

        sqliteDB = new DatabaseHelper(this);

        editTextFullName = (EditText) findViewById(R.id.fullname);
        editTextGroup = (EditText) findViewById(R.id.group_user);
        editTextEmail = (EditText) findViewById(R.id.email);
        editTextPassword = (EditText) findViewById(R.id.password);

        progressBar = (ProgressBar) findViewById(R.id.progressBar);

        signaturePad = (SignaturePad) findViewById(R.id.signature_pad);
        signaturePad.setOnSignedListener(new SignaturePad.OnSignedListener() {

            @Override
            public void onStartSigning() {
                Toast.makeText(RegisterUser.this, R.string.reproducible_signature,
                        Toast.LENGTH_LONG).show();
            }
            @Override
            public void onSigned() {
                //Event triggered when the pad is signed
                mClearButton.setEnabled(true);
            }
            @Override
            public void onClear() {
                //Event triggered when the pad is cleared
                mClearButton.setEnabled(false);
            }
        });

        mClearButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                signaturePad.clear();
            }
        });

    }


       @Override
    public void onClick(View view) {
        switch (view.getId()){
            case R.id.banner:
                startActivity(new Intent(RegisterUser.this, AboutUs.class));
                break;
            case R.id.registerUser:
                registerUser();
                break;
            case R.id.userAccount:
                startActivity(new Intent(RegisterUser.this, MainActivity.class));
                break;
        }
    }

    @SuppressLint("SimpleDateFormat")
    private static final DateFormat dateformat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    private void getVar() {
        // Collect input data
        fullname = editTextFullName.getText().toString().trim();
        email = editTextEmail.getText().toString().trim();
        password = editTextPassword.getText().toString().trim();
        group_user = editTextGroup.getText().toString().trim();
        register_signature = SignaturePadToByte(signaturePad);
        signature = Base64.encodeToString(register_signature, Base64.DEFAULT);
        created_on = dateformat.format(System.currentTimeMillis());
        last_updated = dateformat.format(System.currentTimeMillis());
        isCurrentUser = "false";
        isBilledUser = "true";
    }

//    private void AddSME() {
//        progressBar.setVisibility(View.VISIBLE);
//        StringRequest stringRequest = new StringRequest(Request.Method.GET, URL_SME,
//                new Response.Listener<String>() {
//                    @Override
//                    public void onResponse(String response) {
//                        try {
//                            //converting the string to json array object
//                            JSONArray array = new JSONArray(response);
//
//                            //traversing through all the object
//                            for (int i = 0; i < array.length(); i++) {
//
//                                //getting category object from json array
//                                JSONObject sme = array.getJSONObject(i);
//
//                                // adding category to category list
//                                final Integer sme_id = sme.getInt("sme_id");
//                                final String sme_name = sme.getString("sme_name");
//                                final String sme_address = sme.getString("sme_address");
//                                byte[] sme_logo = Base64.decode(sme.getString("sme_logo"), Base64.DEFAULT);
//                                final String sme_phone1 = sme.getString("sme_phone1");
//                                final String sme_phone2 = sme.getString("sme_phone2");
//
//                                SQLiteDatabase db = sqliteDB.getWritableDatabase();
//
//                                ContentValues newValues = new ContentValues();
//
//                                newValues.put("sme_id", sme_id);
//                                newValues.put("sme_name", sme_name);
//                                newValues.put("sme_address", sme_address);
//                                newValues.put("sme_logo", sme_logo);
//                                newValues.put("sme_phone1", sme_phone1);
//                                newValues.put("sme_phone2", sme_phone2);
//
//                                long res = db.insertWithOnConflict("tbl_sme", null, newValues, SQLiteDatabase.CONFLICT_REPLACE);
//                                if (res > 0) {
//                                    Toast.makeText(RegisterUser.this, R.string.data_are_synced, Toast.LENGTH_SHORT).show();
//                                } else {
//                                    Toast.makeText(RegisterUser.this, R.string.failed_to_sync_data, Toast.LENGTH_SHORT).show();
//                                }
//                                db.close();
//                            }
//                            progressBar.setVisibility(View.GONE);
//                        } catch (JSONException e) {
//                            e.printStackTrace();
//                        }
//                    }
//                },
//                new Response.ErrorListener() {
//                    @Override
//                    public void onErrorResponse(VolleyError error) {
//                        Toast.makeText(RegisterUser.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
//                    }
//                });
//        //adding our string request to queue
//        Volley.newRequestQueue(this).add(stringRequest);
//    }

    private void registerUser() {
        getVar();

        // Validate user input
        if (!validateInputs(fullname, email, password, register_signature)) {
            return;  // Validations handle their own error display
        }

        progressBar.setVisibility(View.VISIBLE);

        // Create user with Firebase Authentication
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String uid = FirebaseAuth.getInstance().getUid();
                        User user = new User(fullname, email);
//                        AddSME();
                        saveUserToDatabase(uid, user, email, fullname, group_user, password, signature, created_on, last_updated, isCurrentUser, isBilledUser);
                    } else {
                        Toast.makeText(RegisterUser.this, R.string.failed_to_register_online,
                                Toast.LENGTH_LONG).show();
                        Toast.makeText(this, R.string.failed_to_create_user_try_again, Toast.LENGTH_LONG).show();
                        progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private boolean validateInputs(String fullname, String email, String password, byte[] register_signature) {
        if (fullname.isEmpty()) {
            setErrorAndFocus(editTextFullName, R.string.full_name_is_required);
            return false;
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            setErrorAndFocus(editTextEmail, R.string.valid_email_address);
            return false;
        }
        if (password.isEmpty() || password.length() < 6) {
            setErrorAndFocus(editTextPassword, R.string.password_length);
            return false;
        }
        if (signaturePad.isEmpty()) {
            signaturePad.setBackgroundColor(getResources().getColor(R.color.red));
            signaturePad.requestFocus();
            Toast.makeText(this, R.string.signature_required, Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    private void setErrorAndFocus(EditText field, int errorResId) {
        field.setError(getResources().getString(errorResId));
        field.requestFocus();
    }

    public void saveToLocalStorage() {
        getVar();
        sync_status = "" + SYNC_STATUS_FAILED;
        update_status = "" + UPDATE_STATUS_OK;
        boolean isInserted = sqliteDB.insertuserdata(email, fullname, group_user, password, register_signature, created_on, last_updated, isCurrentUser, isBilledUser, sync_status, update_status);
        if (isInserted) {
            Toast.makeText(RegisterUser.this, R.string.registered_on_phone,
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(RegisterUser.this, R.string.failed_to_register_on_phone,
                    Toast.LENGTH_LONG).show();
        }
    }

    public void saveToBothStorage() {
        getVar();
        sync_status = "" + SYNC_STATUS_OK;
        update_status = "" + UPDATE_STATUS_OK;
        boolean isInserted = sqliteDB.insertuserdata(email, fullname, group_user, password, register_signature, created_on, last_updated, isCurrentUser, isBilledUser, sync_status, update_status);
        if (isInserted) {
            Toast.makeText(RegisterUser.this, R.string.registered_on_phone,
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(RegisterUser.this, R.string.failed_to_register_on_phone,
                    Toast.LENGTH_LONG).show();
        }
    }

    private void saveUserToDatabase(String uid, User user, String email, String fullname, String group_user, String password,
                                    String signature, String created_on, String last_updated, String isCurrentUser, String isBilledUser) {
        FirebaseDatabase.getInstance().getReference("Users")
                .child(uid)
                .setValue(user)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        sendDataToSQLDatabase(email, fullname, group_user, password, signature, created_on, last_updated, isCurrentUser, isBilledUser);
                    } else {
                        Toast.makeText(this, R.string.failed_to_create_user_try_again, Toast.LENGTH_LONG).show();
                        progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void sendDataToSQLDatabase(String email, String fullname, String group_user, String password,
                                       String signature, String created_on, String last_updated, String isCurrentUser, String isBilledUser) {
        RequestQueue queue = Volley.newRequestQueue(this);
        StringRequest request = new StringRequest(Request.Method.POST, SIGN_URL,
                response -> handleMySQLServerResponse(response),
                error -> {
                    Toast.makeText(this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                    saveToLocalStorage();
                }) {
            @Override
            public String getBodyContentType() {
                return "application/x-www-form-urlencoded; charset=UTF-8";
            }

            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("email", email);
                params.put("fullname", fullname);
                params.put("group_user", group_user);
                params.put("password", password);
                params.put("register_signature", signature);
                params.put("created_on", created_on);
                params.put("last_updated", last_updated);
                params.put("isCurrentUser", isCurrentUser);
                params.put("isBilledUser", isBilledUser);
                return params;
            }
        };
        request.setRetryPolicy(new DefaultRetryPolicy(5000, 1, DefaultRetryPolicy.DEFAULT_MAX_RETRIES));
        queue.add(request);
    }

    private void handleMySQLServerResponse(String response) {
        try {
            JSONObject jsonObject = new JSONObject(response);
            String message = jsonObject.getString("message");
            if (message.equals("User registered successfully")) {
                saveToBothStorage();
                Toast.makeText(RegisterUser.this, R.string.registered_online,
                        Toast.LENGTH_LONG).show();
            } else {
                saveToLocalStorage();
            }
            // Proceed as necessary, e.g., finish activity
            finish();

        } catch (JSONException e) {
            e.printStackTrace();
            // Save locally in case of parse error
            saveToLocalStorage();
            finish();
        }
    }

    private byte[] SignaturePadToByte(SignaturePad signaturePad) {
        Bitmap bitmap = signaturePad.getSignatureBitmap();
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream);
        byte[]bytes = stream.toByteArray();
        return bytes;
    }
}