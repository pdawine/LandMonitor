package com.google.codelab.mlkit;

import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_OK;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_OK;
import static com.google.codelab.mlkit.urlHelper.UPDATE_FARMER_URL;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.yalantis.ucrop.UCrop;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class EditFarmerActivity extends AppCompatActivity {

    private ImageView imageView;
    private EditText farmerIdEt, firstNameEt, surnameEt, fullNameEt, ageEt, telEt, cinEt;
    private CheckBox productionEt, commerceEt;
    private RadioButton maleEt, femaleEt;
    private Switch hhEt;
    private TextView enumeratorEt;
    private Button saveBtn, cancelBtn;

    private static final int IMAGE_PICK_GALLERY_CODE = 103;
    private static final int IMAGE_PICK_CAMERA_CODE = 102;
    private static final int CAMERA_REQUEST_CODE = 100;
    private static final int STORAGE_REQUEST_CODE = 101;

    private String[] cameraPermissions;
    private String[] storagePermissions;
    private Uri imageUri;

    private DatabaseHelper dbHelper;
    private RequestQueue requestQueue;

    private boolean editMode = false;

    // farmer fields
    private String farmer_id, farmer_firstname, farmer_surname, farmer_sex, farmer_age, farmer_hh,  farmer_cin, farmer_production, farmer_commerce, farmer_tel,farmer_quantized_base64, farmer_biometric_sha, farmer_biometric_hmac, farmer_enumerator, farmer_sync_status, farmer_update_status;
    private byte[] farmer_photo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_farmer);

        imageView = findViewById(R.id.image_view);
        farmerIdEt = findViewById(R.id.farmer_id);
        firstNameEt = findViewById(R.id.firstname);
        surnameEt = findViewById(R.id.surname);
        fullNameEt = findViewById(R.id.fullName);
        ageEt = findViewById(R.id.age);
        telEt = findViewById(R.id.tel);
        cinEt = findViewById(R.id.cin);
        hhEt = findViewById(R.id.sw_household);
        maleEt = findViewById(R.id.radioMale);
        femaleEt = findViewById(R.id.radioFemale);
        commerceEt = findViewById(R.id.commerce);
        productionEt = findViewById(R.id.production);
        enumeratorEt = findViewById(R.id.farm_enumerator);
        saveBtn = findViewById(R.id.saveButton);
        cancelBtn = findViewById(R.id.cancelButton);

        dbHelper = new DatabaseHelper(this);
        requestQueue = Volley.newRequestQueue(this);

        cameraPermissions = new String[]{Manifest.permission.CAMERA, Manifest.permission.WRITE_EXTERNAL_STORAGE};
        storagePermissions = new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE};

        // receive intent extras
        Intent intent = getIntent();
        editMode = intent.getBooleanExtra("editMode", false);
        if (editMode) {
            farmer_id = intent.getStringExtra("FARMER_ID");
            farmer_firstname = intent.getStringExtra("FARMER_FIRSTNAME");
            farmer_surname = intent.getStringExtra("FARMER_SURNAME");
            farmer_photo = intent.getByteArrayExtra("FARMER_PHOTO");
            farmer_sex = intent.getStringExtra("FARMER_SEX");
            farmer_age = intent.getStringExtra("FARMER_AGE");
            farmer_hh = intent.getStringExtra("FARMER_HH");
            farmer_cin = intent.getStringExtra("FARMER_CIN");
            farmer_production = intent.getStringExtra("FARMER_PRODUCTION");
            farmer_commerce = intent.getStringExtra("FARMER_COMMERCE");
            farmer_tel = intent.getStringExtra("FARMER_TEL");
            farmer_quantized_base64 = intent.getStringExtra("QUANTIZED_VEC");
            farmer_biometric_sha = intent.getStringExtra("BIOMETRIC_SHA");
            farmer_biometric_hmac = intent.getStringExtra("BIOMETRIC_HMAC");
            farmer_enumerator = intent.getStringExtra("FARMER_ENUMERATOR");
            farmer_sync_status = intent.getStringExtra("FARMER_SYNC_STATUS");
            farmer_update_status = intent.getStringExtra("FARMER_UPDATE_STATUS");

            // populate
            farmerIdEt.setText(farmer_id);
            firstNameEt.setText(farmer_firstname);
            surnameEt.setText(farmer_surname);
            fullNameEt.setText(farmer_firstname + " " + farmer_surname);
            ageEt.setText(farmer_age);
            telEt.setText(farmer_tel);
            cinEt.setText(farmer_cin);
            if(farmer_production.equals("Production")){
                productionEt.setChecked(true);
            } else {
                productionEt.setChecked(false);
            }
            if(farmer_commerce.equals("Commerce")){
                commerceEt.setChecked(true);
            } else {
                commerceEt.setChecked(false);
            }

            if(farmer_sex.equals("Male")){
                maleEt.setChecked(true);
            } else {
                femaleEt.setChecked(true);
            }
            if (farmer_hh.equals("yes")) {
                hhEt.setChecked(true);
            }
            enumeratorEt.setText(farmer_enumerator);
            if (farmer_photo != null && farmer_photo.length > 0) {
                Bitmap bmp = BitmapFactory.decodeByteArray(farmer_photo, 0, farmer_photo.length);
                imageView.setImageBitmap(bmp);
            }
        }

        imageView.setOnClickListener(v -> imagePickDialog());

        saveBtn.setOnClickListener(v -> {
            if (editMode) {
                saveChanges();
            } else {
                Toast.makeText(this, "Not in edit mode", Toast.LENGTH_SHORT).show();
            }
        });

        cancelBtn.setOnClickListener(v -> finish());
    }

    private void imagePickDialog() {
        String[] options = {getResources().getString(R.string.camera), getResources().getString(R.string.gallery)};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.select_for_image);
        builder.setItems(options, (dialogInterface, i) -> {
            if (i == 0) {
                if (!checkCameraPermission()) requestCameraPermission();
                else pickFromCamera();
            } else {
                if (!checkStoragePermission()) requestStoragePermission();
                else pickFromStorage();
            }
        });
        builder.create().show();
    }

    private void pickFromStorage() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK);
        galleryIntent.setType("image/*");
        startActivityForResult(galleryIntent, IMAGE_PICK_GALLERY_CODE);
    }

    private void pickFromCamera() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.TITLE, R.string.image_title);
        values.put(MediaStore.Images.Media.DESCRIPTION, R.string.image_description);
        imageUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);
        startActivityForResult(cameraIntent, IMAGE_PICK_CAMERA_CODE);
    }

    private boolean checkStoragePermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestStoragePermission() {
        ActivityCompat.requestPermissions(this, storagePermissions, STORAGE_REQUEST_CODE);
    }

    private boolean checkCameraPermission() {
        boolean cameraGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean storageGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        return cameraGranted && storageGranted;
    }

    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(this, cameraPermissions, CAMERA_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST_CODE) {
            if (grantResults.length > 1 && grantResults[0] == PackageManager.PERMISSION_GRANTED && grantResults[1] == PackageManager.PERMISSION_GRANTED) {
                pickFromCamera();
            } else {
                Toast.makeText(this, R.string.camera_permission_required, Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == STORAGE_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED)
                pickFromStorage();
            else
                Toast.makeText(this, R.string.storage_permission_required, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            File dest = new File(getCacheDir(), "cropped_img.jpg");
            Uri destUri = Uri.fromFile(dest);
            if (requestCode == IMAGE_PICK_GALLERY_CODE && data != null) {
                Uri src = data.getData();
                UCrop.of(src, destUri).withAspectRatio(1, 1).withMaxResultSize(500, 500).withOptions(getOptions()).start(this);
            } else if (requestCode == IMAGE_PICK_CAMERA_CODE) {
                UCrop.of(imageUri, destUri).withAspectRatio(1, 1).withMaxResultSize(500, 500).withOptions(getOptions()).start(this);
            } else if (requestCode == UCrop.REQUEST_CROP && data != null) {
                Uri resultUri = UCrop.getOutput(data);
                if (resultUri != null) imageView.setImageURI(resultUri);
            } else if (requestCode == UCrop.RESULT_ERROR) {
                Throwable err = UCrop.getError(data);
                if (err != null) err.printStackTrace();
            }
        }
    }

    private UCrop.Options getOptions() {
        UCrop.Options options = new UCrop.Options();
        options.setFreeStyleCropEnabled(true);
        options.setHideBottomControls(false);
        return options;
    }

    private byte[] ImageViewToByte(ImageView iv) {
        try {
            if (iv.getDrawable() == null) return null;
            Bitmap bitmap = ((BitmapDrawable) iv.getDrawable()).getBitmap();
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream);
            return stream.toByteArray();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void saveChanges() {
        // gather updated values
        final String id = farmerIdEt.getText().toString().trim();
        final String firstname = firstNameEt.getText().toString().trim();
        final String surname = surnameEt.getText().toString().trim();
        final String age = ageEt.getText().toString().trim();
        final String tel = telEt.getText().toString().trim();
        final String cin = cinEt.getText().toString().trim();
        final String enumerator = enumeratorEt.getText().toString().trim();
        final byte[] photo = ImageViewToByte(imageView);

        // if quantized vector provided as extra keep it; otherwise leave null (editing biometric rarely changes here)
        String quantizedBase64 = farmer_quantized_base64;

        // compute sha/hmac if missing and quantized available
        String shaHex = farmer_biometric_sha;
        String hmacHex = farmer_biometric_hmac;
        if ((shaHex == null || shaHex.isEmpty() || hmacHex == null || hmacHex.isEmpty()) && quantizedBase64 != null && !quantizedBase64.isEmpty()) {
            try {
                byte[] quantized = Base64.decode(quantizedBase64, Base64.NO_WRAP);
                shaHex = DatabaseHelper.computeSha256Hex(quantized);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    hmacHex = dbHelper.computeHmacHex(quantized);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (id.isEmpty()) {
            Toast.makeText(this, R.string.missing_value, Toast.LENGTH_SHORT).show();
            return;
        }

        final String finalSha = shaHex;
        final String finalHmac = hmacHex;
        final String finalQuantizedBase64 = quantizedBase64;
        final String imageEncoded = (photo != null && photo.length > 0) ? Base64.encodeToString(photo, Base64.DEFAULT) : "";

        // update local DB statuses depending on network result
        if (!checkNetworkConnection()) {
            updateToLocalStorage(id, firstname, surname, photo, age, "", cin, "", "", tel, enumerator, finalQuantizedBase64, finalSha, finalHmac);
            return;
        }

        // send update to server
        StringRequest req = new StringRequest(Request.Method.POST, UPDATE_FARMER_URL,
                new Response.Listener<String>() {
                    @RequiresApi(api = Build.VERSION_CODES.M)
                    @Override
                    public void onResponse(String response) {
                        try {
                            JSONObject obj = new JSONObject(response);
                            String message = obj.optString("message", "");
                            if (message.toLowerCase().contains("updated") || obj.optBoolean("success", false)) {
                                updateToBothStorage(id, firstname, surname, photo, age, "", cin, "", "", tel, enumerator, finalQuantizedBase64, finalSha, finalHmac);
                                Toast.makeText(EditFarmerActivity.this, R.string.updated_in_the_server, Toast.LENGTH_SHORT).show();
                            } else {
                                updateToLocalStorage(id, firstname, surname, photo, age, "", cin, "", "", tel, enumerator, finalQuantizedBase64, finalSha, finalHmac);
                            }
                        } catch (JSONException e) {
                            e.printStackTrace();
                            updateToLocalStorage(id, firstname, surname, photo, age, "", cin, "", "", tel, enumerator, finalQuantizedBase64, finalSha, finalHmac);
                        }
                        finish();
                    }
                }, new Response.ErrorListener() {
            @RequiresApi(api = Build.VERSION_CODES.M)
            @Override
            public void onErrorResponse(VolleyError error) {
                error.printStackTrace();
                updateToLocalStorage(id, firstname, surname, photo, age, "", cin, "", "", tel, enumerator, finalQuantizedBase64, finalSha, finalHmac);
                Toast.makeText(EditFarmerActivity.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                finish();
            }
        }) {
            @Nullable
            @Override
            protected Map<String, String> getParams() throws AuthFailureError {
                Map<String, String> params = new HashMap<>();
                params.put("farmer_id", id);
                params.put("firstname", firstname);
                params.put("surname", surname);
                params.put("age", age);
                params.put("cin", cin);
                params.put("tel", tel);
                params.put("enumerator", enumerator);
                params.put("photo", imageEncoded);
                if (finalQuantizedBase64 != null)
                    params.put("quantized_base64", finalQuantizedBase64);
                if (finalSha != null) params.put("biometric_sha", finalSha);
                if (finalHmac != null) params.put("biometric_hmac", finalHmac);
                return params;
            }
        };
        req.setRetryPolicy(new DefaultRetryPolicy(5000, 1, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        requestQueue.add(req);
    }

    private void updateToLocalStorage(String id, String firstname, String surname, byte[] photo, String age, String hh, String cin, String production, String commerce, String tel, String enumerator, String quantizedBase64, String shaHex, String hmacHex) {
        String syncStatus = String.valueOf(SYNC_STATUS_FAILED);
        String updateStatus = String.valueOf(UPDATE_STATUS_FAILED);
        // updateFarmer returns number of rows updated
        int rows = dbHelper.updateFarmer(id, firstname, surname, null, age, hh, cin, production, commerce, tel, enumerator, quantizedBase64, shaHex, hmacHex, syncStatus, updateStatus);
        if (rows > 0)
            Toast.makeText(this, R.string.updated_in_the_phone, Toast.LENGTH_SHORT).show();
        else
            Toast.makeText(this, R.string.failed_to_update_in_the_phone, Toast.LENGTH_SHORT).show();
    }

    private void updateToBothStorage(String id, String firstname, String surname, byte[] photo, String age, String hh, String cin, String production, String commerce, String tel, String enumerator, String quantizedBase64, String shaHex, String hmacHex) {
        String syncStatus = String.valueOf(SYNC_STATUS_OK);
        String updateStatus = String.valueOf(UPDATE_STATUS_OK);
        int rows = dbHelper.updateFarmer(id, firstname, surname, null, age, hh, cin, production, commerce, tel, enumerator, quantizedBase64, shaHex, hmacHex, syncStatus, updateStatus);
        if (rows > 0)
            Toast.makeText(this, R.string.updated_in_the_phone, Toast.LENGTH_SHORT).show();
        else
            Toast.makeText(this, R.string.failed_to_update_in_the_phone, Toast.LENGTH_SHORT).show();
    }

    public boolean checkNetworkConnection() {
        ConnectivityManager cm = (ConnectivityManager) this.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo ni = cm != null ? cm.getActiveNetworkInfo() : null;
        return ni != null && ni.isConnected();
    }
}