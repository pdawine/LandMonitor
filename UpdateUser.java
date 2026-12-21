package com.google.codelab.mlkit;


import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_OK;
import static com.google.codelab.mlkit.urlHelper.UPDATE_USER_URL;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.github.gcacace.signaturepad.views.SignaturePad;
import com.google.firebase.auth.FirebaseAuth;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;

public class UpdateUser extends AppCompatActivity implements View.OnClickListener{
    private TextView userAccount;
    private EditText editTextFullName, editTextGroup, editTextEmail, editTextPassword;
    private ProgressBar progressBar;
    private Button updateUser, mClearButton;
    private DatabaseHelper dbHelper;
    private ImageView banner;
    private SignaturePad signaturePad;
    private Boolean editMode = false;

    private FirebaseAuth mAuth;
    private String email, password, fullname, group_user, signature, created_on, last_updated, isCurrentUser, isBilledUser, sync_status, update_status;
    private byte[] register_signature;
    private  Bitmap bitmap_signature;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_update_user);

        mAuth = FirebaseAuth.getInstance();
        banner = (ImageView) findViewById(R.id.banner);
        banner.setOnClickListener(this);

        mClearButton = (Button) findViewById(R.id.mClearButton);

        userAccount = (TextView) findViewById(R.id.userAccount);
        userAccount.setOnClickListener(this);

        updateUser = (Button) findViewById(R.id.updateUser);
        updateUser.setOnClickListener(this);

        dbHelper = new DatabaseHelper(this);

        editTextFullName = (EditText) findViewById(R.id.fullname);
        editTextGroup = (EditText) findViewById(R.id.group_user);
        editTextEmail = (EditText) findViewById(R.id.email);
        editTextPassword = (EditText) findViewById(R.id.password);

        progressBar = (ProgressBar) findViewById(R.id.progessBar);

        signaturePad = (SignaturePad) findViewById(R.id.signature_pad);
        signaturePad.setOnSignedListener(new SignaturePad.OnSignedListener() {

            @Override
            public void onStartSigning() {
                Toast.makeText(UpdateUser.this, R.string.reproducible_signature,
                        Toast.LENGTH_LONG).show();
            }

            @Override
            public void onSigned() {
                //Event triggered when the pad is signed
                mClearButton.setEnabled(true);
//                updateUser.setEnabled(true);
            }
            @Override
            public void onClear() {
                //Event triggered when the pad is cleared
                mClearButton.setEnabled(false);
//                updateUser.setEnabled(false);
            }
        });

        mClearButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                signaturePad.clear();
            }
        });

        Intent intent = getIntent();
        editMode = intent.getBooleanExtra("editMode", editMode);

        if (editMode) {
            email = intent.getStringExtra("EMAIL");
            fullname = intent.getStringExtra("FULLNAME");
            group_user = intent.getStringExtra("GROUP_USER");
            password = intent.getStringExtra("PASSWORD");
            register_signature = intent.getByteArrayExtra("REGISTER_SIGNATURE");
            bitmap_signature = BitmapFactory.decodeByteArray(register_signature,0, register_signature.length);
            created_on = intent.getStringExtra("CREATED_ON");
            sync_status = intent.getStringExtra("SYNC_STATUS");

            editTextEmail.setText(email);
            editTextFullName.setText(fullname);
            editTextGroup.setText(group_user);
            editTextPassword.setText(password);
            if(bitmap_signature != null){
                signaturePad.setSignatureBitmap(bitmap_signature);
            }
        }
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()){
            case R.id.banner:
                startActivity(new Intent(UpdateUser.this, AboutUs.class));
                break;
            case R.id.updateUser:
                getVar();
                // Validate user input
                if (!validateInputs(fullname, email, password, register_signature)) {
                    return;  // Validations handle their own error display
                }
                updateUser(email, fullname, group_user, password, signature, created_on, last_updated, isCurrentUser, isBilledUser);
                break;
            case R.id.userAccount:
                startActivity(new Intent(UpdateUser.this, MainActivity.class));
                break;
        }
    }

    @SuppressLint("SimpleDateFormat")
    private static final DateFormat dateformat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    private void getVar() {
        email = editTextEmail.getText().toString().trim();
        password = editTextPassword.getText().toString().trim();
        fullname = editTextFullName.getText().toString().trim();
        group_user = editTextGroup.getText().toString().trim();
        register_signature = SignaturePadToByte(signaturePad);
        signature = Base64.encodeToString(register_signature, Base64.DEFAULT);
        last_updated = dateformat.format(System.currentTimeMillis());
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

    public void updateToLocalStorage() {
        getVar();
        update_status = "" + UPDATE_STATUS_FAILED;
        Boolean isUpdated = dbHelper.updateuserdata(email, fullname, group_user, password, register_signature, created_on, last_updated, sync_status, update_status);
        if (isUpdated){
            Toast.makeText(UpdateUser.this,R.string.updated_in_the_phone,Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
            finish();
        } else {
            Toast.makeText(UpdateUser.this,R.string.user_not_updated,Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
        }
    }

    public void updateToBothStorage() {
        getVar();
        update_status = "" + UPDATE_STATUS_OK;
        Boolean isUpdated = dbHelper.updateuserdata(email, fullname, group_user, password, register_signature, created_on, last_updated, sync_status, update_status);
        if (isUpdated){
            Toast.makeText(UpdateUser.this,R.string.updated_in_the_phone,Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
            finish();
        } else {
            Toast.makeText(UpdateUser.this,R.string.user_not_updated,Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
        }
    }

    private void updateUser(String email, String fullname, String group_user, String password, String signature, 
                            String created_on, String last_updated, String isCurrentUser, String isBilledUser) {        if(editMode) {
            if (checkNetworkConnection()) {
                // creating a new variable for our request queue
                RequestQueue queue = Volley.newRequestQueue(UpdateUser.this);

                StringRequest stringRequest = new StringRequest(Request.Method.POST, UPDATE_USER_URL,
                        new Response.Listener<String>() {
                            @Override
                            public void onResponse(String response) {
                                Log.e("TAG", "RESPONSE IS " + response);
                                try {
                                    JSONObject jsonObject = new JSONObject(response);
                                    String message = jsonObject.getString("message");
                                    Toast.makeText(UpdateUser.this, message, Toast.LENGTH_SHORT).show();
                                    if (message.equals("updated in the server!")) {
                                        Toast.makeText(UpdateUser.this, R.string.updated_in_the_server, Toast.LENGTH_LONG).show();
                                        updateToBothStorage();
                                    } else {
                                        updateToLocalStorage();
                                    }
                                    startActivity(new Intent(UpdateUser.this, ListUserActivity.class));
                                } catch (JSONException e) {
                                    e.printStackTrace();
                                }
                            }
                        }, new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Toast.makeText(UpdateUser.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                        updateToLocalStorage();
                        Toast.makeText(UpdateUser.this, R.string.updated_in_the_phone, Toast.LENGTH_LONG).show();
                        startActivity(new Intent(UpdateUser.this, ListUserActivity.class));
                    }
                })
                {
                    @Nullable
                    @Override
                    protected Map<String, String> getParams() throws AuthFailureError {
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
                stringRequest.setRetryPolicy(new DefaultRetryPolicy(5 * 1000, 1, DefaultRetryPolicy.DEFAULT_MAX_RETRIES ));
                queue.add(stringRequest);

            } else {
                updateToLocalStorage();
                Toast.makeText(UpdateUser.this, R.string.updated_in_the_phone, Toast.LENGTH_SHORT).show();
                startActivity(new Intent(UpdateUser.this, ListUserActivity.class));
            }
        }
    }

    public boolean checkNetworkConnection() {
        ConnectivityManager connectivityManager = (ConnectivityManager) this.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
        return networkInfo != null && networkInfo.isConnected();
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return super.onSupportNavigateUp();
    }
 
    private byte[] SignaturePadToByte(SignaturePad signaturePad) {
        Bitmap bitmap = signaturePad.getSignatureBitmap();
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream);
        byte[]bytes = stream.toByteArray();
        return bytes;
    }
}