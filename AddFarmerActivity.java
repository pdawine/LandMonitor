// Copyright 2018 Google LLC
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.google.codelab.mlkit;

import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_AGE;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_CIN;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_COMMERCE;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_ENUMERATOR;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_FIRSTNAME;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_HH;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_HMAC;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_ID;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_PHOTO;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_PRODUCTION;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_QUANT_VEC;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_SEX;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_SHA;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_SURNAME;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_TEL;
import static com.google.codelab.mlkit.urlHelper.FARMER_URL;

import android.Manifest;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PointF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Pair;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceContour;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.yalantis.ucrop.UCrop;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public class AddFarmerActivity extends AppCompatActivity implements AdapterView.OnItemSelectedListener {
    private static final String TAG = "MainActivity";
    private ImageView mImageView;
    private Button mFaceButton, mSaveButton, mCancelButton;
    private Bitmap mSelectedImage;
    private GraphicOverlay mGraphicOverlay;

    // Max width (portrait mode)
    private Integer mImageMaxWidth;
    // Max height (portrait mode)
    private Integer mImageMaxHeight;
    private byte[] bytes;

    private EditText farmerIdEt, firstNameEt, surnameEt, fullNameEt, ageEt, telEt, cinEt;

    private Switch sw_household;
    private RadioButton radioMale, radioFemale;
    private CheckBox checkProduction, checkCommerce;
    private TextView farmer_enumeratorEt;
    private List<Face> mLastFaces = null;

    private static final int CAMERA_REQUEST_CODE = 100;
    private static final int STORAGE_REQUEST_CODE = 101;

    private static final int IMAGE_PICK_CAMERA_CODE = 102;
    private static final int IMAGE_PICK_GALLERY_CODE = 103;

    String[] cameraPermissions;
    String[] storagePermissions;

    private Uri imageUri;
    private String userID;

    /**
     * Number of results to show in the UI.
     */
    private static final int RESULTS_TO_SHOW = 3;
    /**
     * Dimensions of inputs.
     */
    private static final int DIM_IMG_SIZE_X = 224;
    private static final int DIM_IMG_SIZE_Y = 224;

    // Max points to use per contour (tune these sizes as desired)
    private static final int MAX_FACE_POINTS = 33;
    private static final int MAX_EYE_POINTS = 8;
    private static final int MAX_NOSE_BRIDGE_POINTS = 4;
    private static final int MAX_LIP_POINTS = 10;

    // Order of contours to include
    private static final int[] CONTOUR_TYPES = new int[]{
            FaceContour.FACE,
            FaceContour.LEFT_EYE,
            FaceContour.RIGHT_EYE,
            FaceContour.NOSE_BRIDGE,
            FaceContour.UPPER_LIP_TOP,
            FaceContour.LOWER_LIP_BOTTOM
    };

    // Corresponding max points per contour in same order
    private static final int[] CONTOUR_MAX_POINTS = new int[]{
            MAX_FACE_POINTS,
            MAX_EYE_POINTS,
            MAX_EYE_POINTS,
            MAX_NOSE_BRIDGE_POINTS,
            MAX_LIP_POINTS,
            MAX_LIP_POINTS
    };

    // Total length = 2 coords * totalPoints
    private static final int TOTAL_POINTS =
            MAX_FACE_POINTS + MAX_EYE_POINTS + MAX_EYE_POINTS + MAX_NOSE_BRIDGE_POINTS + MAX_LIP_POINTS + MAX_LIP_POINTS;
    private static final int VECTOR_LENGTH = TOTAL_POINTS * 2;

    public static float[] extractNormalizedContourVector(Face face) {
        float[] vector = new float[VECTOR_LENGTH];

        if (face == null) return vector;

        float cx = 0f, cy = 0f;
        int count = 0;
        for (int contourType : CONTOUR_TYPES) {
            List<PointF> pts = face.getContour(contourType) != null ? face.getContour(contourType).getPoints() : null;
            if (pts == null) continue;
            for (PointF p : pts) {
                cx += p.x;
                cy += p.y;
                count++;
            }
        }
        if (count == 0) {
            cx = face.getBoundingBox().centerX();
            cy = face.getBoundingBox().centerY();
        } else {
            cx /= count;
            cy /= count;
        }

        float leftEyeCx = 0f, leftEyeCy = 0f, leftCount = 0f;
        float rightEyeCx = 0f, rightEyeCy = 0f, rightCount = 0f;

        List<PointF> leftEyePts = face.getContour(FaceContour.LEFT_EYE) != null ? face.getContour(FaceContour.LEFT_EYE).getPoints() : null;
        List<PointF> rightEyePts = face.getContour(FaceContour.RIGHT_EYE) != null ? face.getContour(FaceContour.RIGHT_EYE).getPoints() : null;

        if (leftEyePts != null) {
            for (PointF p : leftEyePts) { leftEyeCx += p.x; leftEyeCy += p.y; leftCount++; }
        }
        if (rightEyePts != null) {
            for (PointF p : rightEyePts) { rightEyeCx += p.x; rightEyeCy += p.y; rightCount++; }
        }

        if (leftCount > 0) { leftEyeCx /= leftCount; leftEyeCy /= leftCount; }
        if (rightCount > 0) { rightEyeCx /= rightCount; rightEyeCy /= rightCount; }

        double iod;
        if (leftCount > 0 && rightCount > 0) {
            iod = Math.hypot(leftEyeCx - rightEyeCx, leftEyeCy - rightEyeCy);
        } else {
            iod = Math.max(1.0, face.getBoundingBox().width() / 5.0);
        }
        if (iod < 1.0) iod = 1.0;

        int writeIdx = 0;
        for (int i = 0; i < CONTOUR_TYPES.length; i++) {
            int cType = CONTOUR_TYPES[i];
            int maxPts = CONTOUR_MAX_POINTS[i];

            List<PointF> pts = face.getContour(cType) != null ? face.getContour(cType).getPoints() : null;
            if (pts == null || pts.size() == 0) {
                for (int p = 0; p < maxPts; p++) {
                    vector[writeIdx++] = 0f;
                    vector[writeIdx++] = 0f;
                }
                continue;
            }

            int taken = 0;
            for (PointF p : pts) {
                if (taken >= maxPts) break;
                vector[writeIdx++] = (p.x - cx) / (float) iod;
                vector[writeIdx++] = (p.y - cy) / (float) iod;
                taken++;
            }
            for (int p = taken; p < maxPts; p++) {
                vector[writeIdx++] = 0f;
                vector[writeIdx++] = 0f;
            }
        }

        if (writeIdx != VECTOR_LENGTH) {
            return new float[VECTOR_LENGTH];
        }
        return vector;
    }

    private final PriorityQueue<Map.Entry<String, Float>> sortedLabels =
            new PriorityQueue<>(
                    RESULTS_TO_SHOW,
                    new Comparator<Map.Entry<String, Float>>() {
                        @Override
                        public int compare(Map.Entry<String, Float> o1, Map.Entry<String, Float> o2) {
                            return (o1.getValue()).compareTo(o2.getValue());
                        }
                    });

    private DatabaseHelper mDbHelper;
    private String farmer_id, farmer_firstname, farmer_surname, image_encoded, farmer_sex, farmer_age, farmer_hh, farmer_cin, farmer_production, farmer_commerce, farmer_tel, quantized_vector, biometric_sha, biometric_hmac, farmer_enumerator, farmer_created_at, farmer_updated_at, farmer_sync_status, farmer_update_status;
    private byte[] farmer_photo;

    private RequestQueue requestQueue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_farmer);

        mDbHelper = new DatabaseHelper(this);
        mImageView = findViewById(R.id.image_view);
        mFaceButton = findViewById(R.id.biometryButton);
        mSaveButton = findViewById(R.id.saveButton);
        mCancelButton = findViewById(R.id.cancelButton);

        farmerIdEt = findViewById(R.id.farmer_id);
        firstNameEt = findViewById(R.id.firstname);
        surnameEt = findViewById(R.id.surname);
        fullNameEt = findViewById(R.id.fullName);
        radioMale = findViewById(R.id.radioMale);
        radioFemale = findViewById(R.id.radioFemale);
        checkProduction = findViewById(R.id.production);
        checkCommerce = findViewById(R.id.commerce);
        ageEt = findViewById(R.id.age);
        telEt = findViewById(R.id.tel);
        cinEt = findViewById(R.id.cin);
        sw_household = findViewById(R.id.sw_household);
        farmer_enumeratorEt = findViewById(R.id.farm_enumerator);
        mGraphicOverlay = findViewById(R.id.graphic_overlay);

        requestQueue = Volley.newRequestQueue(this);

        mFaceButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                runFaceContourDetection();
            }
        });

        firstNameEt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                fullNameEt.setText(firstNameEt.getText().toString() + " " + surnameEt.getText().toString());
            }
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                fullNameEt.setText(firstNameEt.getText().toString() + " " + surnameEt.getText().toString());
            }
            @Override
            public void afterTextChanged(Editable editable) {
                fullNameEt.setText(firstNameEt.getText().toString() + " " + surnameEt.getText().toString());
            }
        });
        surnameEt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                fullNameEt.setText(firstNameEt.getText().toString() + " " + surnameEt.getText().toString());
            }
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                fullNameEt.setText(firstNameEt.getText().toString() + " " + surnameEt.getText().toString());
            }
            @Override
            public void afterTextChanged(Editable editable) {
                fullNameEt.setText(firstNameEt.getText().toString() + " " + surnameEt.getText().toString());
            }
        });

        mSaveButton.setOnClickListener(new View.OnClickListener() {
            @RequiresApi(api = Build.VERSION_CODES.M)
            @Override
            public void onClick(View view) {
                if (mLastFaces == null || mLastFaces.size() == 0) {
                    showToast("No detected face to save. Run detection first.");
                    return;
                }
                saveFaceContourDetectionResult(mLastFaces);
                startActivity(new Intent(AddFarmerActivity.this, ListFarmerActivity.class));
            }
        });
        mCancelButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(AddFarmerActivity.this);
                builder.setTitle(R.string.cancel);
                builder.setMessage(R.string.are_you_sure_you_want_to_cancel);
                builder.setCancelable(false);
                builder.setIcon(R.drawable.ic_clear);

                builder.setPositiveButton(R.string.yes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        finish();
                    }
                });
                builder.setNegativeButton(R.string.no, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        dialogInterface.cancel();
                    }
                });
                builder.create().show();
            }
        });

        cameraPermissions = new String[] {Manifest.permission.CAMERA, Manifest.permission.WRITE_EXTERNAL_STORAGE};
        storagePermissions = new String[] {Manifest.permission.WRITE_EXTERNAL_STORAGE};

        mImageView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                imagePickDialog();
            }
        });

        if (checkNetworkConnection()) {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null) {
                userID = user.getUid();
                // Proceed with fetching data
                retrieveUserProfile(userID);
            } else {
                farmer_enumeratorEt.setText(mDbHelper.userEmail());
            }
        } else {
            Toast.makeText(AddFarmerActivity.this, R.string.no_internet, Toast.LENGTH_LONG).show();
            farmer_enumeratorEt.setText(mDbHelper.userEmail());
        }
    }

    private void retrieveUserProfile(String userID) {
        DatabaseReference reference = FirebaseDatabase.getInstance().getReference("Users");
        reference.child(userID).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User userProfile = snapshot.getValue(User.class);
                if (userProfile != null) {
                    String email = userProfile.email;
                    farmer_enumeratorEt.setText(email);
                } else {
                    Toast.makeText(AddFarmerActivity.this, R.string.failed_to_retrieve_profile, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AddFarmerActivity.this, R.string.user_profile_not_retrieved, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void imagePickDialog() {
        String[] options = {getResources().getString(R.string.camera), getResources().getString(R.string.gallery)};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.select_for_image);
        builder.setItems(options, (dialogInterface, i) -> {
            if(i == 0) {
                if(!checkCameraPermission()){
                    requestCameraPermission();
                } else {
                    pickFromCamera();
                }
            } else  if(i == 1) {
                if(!checkStoragePermission()) {
                    requestStoragePermission();
                } else {
                    pickFromStorage();
                }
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

    private boolean checkStoragePermission () {
        boolean result = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == (PackageManager.PERMISSION_GRANTED);
        return result;
    }

    public boolean checkNetworkConnection() {
        ConnectivityManager connectivityManager = (ConnectivityManager)
                this.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo networkInfo = connectivityManager != null ? connectivityManager.getActiveNetworkInfo() : null;
        return networkInfo != null && networkInfo.isConnected();
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void saveToLocalStorage(String id, String firstname, String surname, byte[] photo, String sex, String age,
                                    String hh, String cin, String production, String commerce, String tel, String enumerator, byte[] quantized) {
        // mark as not synced
        String syncStatus = String.valueOf(DatabaseHelper.SYNC_STATUS_FAILED);
        String updateStatus = String.valueOf(DatabaseHelper.UPDATE_STATUS_OK);
        long row = mDbHelper.insertFarmerWithQuantizedBytes(id, firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, quantized, syncStatus, updateStatus);
        if (row != -1) {
            Toast.makeText(this, R.string.inserted_in_the_phone, Toast.LENGTH_LONG).show();
            showToast("Saved biometric (row " + row + ")");
        } else {
            Toast.makeText(this, R.string.failed_to_insert_in_the_phone, Toast.LENGTH_LONG).show();
            showToast("Failed to save biometric");
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void saveToBothStorage(String id, String firstname, String surname, byte[] photo, String sex, String age,
                                   String hh, String cin, String production, String commerce, String tel, String enumerator, byte[] quantized) {
        // mark as synced
        String syncStatus = String.valueOf(DatabaseHelper.SYNC_STATUS_OK);
        String updateStatus = String.valueOf(DatabaseHelper.UPDATE_STATUS_OK);
        long row = mDbHelper.insertFarmerWithQuantizedBytes(id, firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, quantized, syncStatus, updateStatus);
        if (row != -1) {
            Toast.makeText(this, R.string.inserted_in_the_phone, Toast.LENGTH_LONG).show();
            showToast("Saved biometric (row " + row + ")");
        } else {
            Toast.makeText(this, R.string.failed_to_insert_in_the_phone, Toast.LENGTH_LONG).show();
            showToast("Failed to save biometric");
        }
    }


    private void requestStoragePermission () {
        ActivityCompat.requestPermissions(this, storagePermissions, STORAGE_REQUEST_CODE);
    }

    private boolean checkCameraPermission () {
        boolean result = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == (PackageManager.PERMISSION_GRANTED);
        boolean result1 = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == (PackageManager.PERMISSION_GRANTED);

        return result && result1;
    }

    private void requestCameraPermission () {
        ActivityCompat.requestPermissions(this, cameraPermissions, CAMERA_REQUEST_CODE);
    }

    @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP_MR1)
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            case CAMERA_REQUEST_CODE: {
                if (grantResults.length > 0) {
                    boolean cameraAccepted = grantResults[0] == PackageManager.PERMISSION_GRANTED;
                    boolean storageAccepted = grantResults[1] == PackageManager.PERMISSION_GRANTED;

                    if (cameraAccepted && storageAccepted) {
                        pickFromCamera();
                    } else {
                        Toast.makeText(this, R.string.camera_permission_required, Toast.LENGTH_SHORT).show();
                    }
                }
            }
            break;
            case STORAGE_REQUEST_CODE: {
                if (grantResults.length > 0) {
                    boolean storageAccepted = grantResults[1] == PackageManager.PERMISSION_GRANTED;
                    if ( storageAccepted) {
                        pickFromStorage();
                    } else {
                        Toast.makeText(this, R.string.storage_permission_required, Toast.LENGTH_SHORT).show();
                    }
                }
            }
            break;
        }
    }

    private Bitmap scaleBitmapKeepAspect(Bitmap src, int targetW, int targetH) {
        if (src == null) return null;
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        if (targetW <= 0 || targetH <= 0) return src;
        float srcRatio = (float) srcW / srcH;
        float targetRatio = (float) targetW / targetH;
        int outW, outH;
        if (srcRatio > targetRatio) { // source is wider than target
            outW = targetW;
            outH = Math.round(targetW / srcRatio);
        } else {
            outH = targetH;
            outW = Math.round(targetH * srcRatio);
        }
        return Bitmap.createScaledBitmap(src, outW, outH, true);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            Uri destinationUri = Uri.fromFile(new File(getCacheDir(), "cropped_img.jpg"));
            // Image picked
            if (requestCode == IMAGE_PICK_GALLERY_CODE && data != null) {
                Uri sourceUri = data.getData();
                UCrop.of(sourceUri, destinationUri)
//                        .withAspectRatio(0f, 0f)
                        .withAspectRatio(1,1)
                        .withMaxResultSize(500, 500)
                        .withOptions(getOptions())
                        .start(this);
            }
            else if(requestCode == IMAGE_PICK_CAMERA_CODE) {
                UCrop.of(imageUri, destinationUri)
//                        .withAspectRatio(0f, 0f)
                        .withAspectRatio(1,1)
                        .withMaxResultSize(500, 500)
                        .withOptions(getOptions())
                        .start(this);
            }
            // Image cropped
            else if (requestCode == UCrop.REQUEST_CROP && data != null) {
                Uri resultUri = UCrop.getOutput(data);
                if (resultUri != null) {
                    mImageView.setImageURI(resultUri);
                    try {
                        InputStream is = getContentResolver().openInputStream(resultUri);
                        Bitmap bitmap = BitmapFactory.decodeStream(is);
                        if (is != null) is.close();
                        // optional: scale bitmap to view/target size
                        Pair<Integer, Integer> target = getTargetedWidthHeight();
                        if (target.first != null && target.second != null) {
//                            bitmap = Bitmap.createScaledBitmap(bitmap, target.first, target.second, true);
                            bitmap = scaleBitmapKeepAspect(bitmap, target.first, target.second);
                        }
                        mSelectedImage = bitmap;
                        mImageView.setImageBitmap(bitmap);
                    } catch (IOException e) {
                        e.printStackTrace();
                        mImageView.setImageURI(resultUri); // fallback
                    }
                }
                // Error handling
            } else if (requestCode == UCrop.RESULT_ERROR) {
                Throwable cropError = UCrop.getError(data);
                if (cropError != null) {
                    cropError.printStackTrace();
                }
            }
        }
    }

    // uCrop Options
    private UCrop.Options getOptions() {
        UCrop.Options options = new UCrop.Options();
        options.setFreeStyleCropEnabled(true);
        options.setHideBottomControls(false);
        return options;
    }

    private byte[] ImageViewToByte(ImageView pImageview) {
        Drawable drawable = pImageview.getDrawable();
        Bitmap bitmap;

        if (drawable instanceof BitmapDrawable) {
            bitmap = ((BitmapDrawable) drawable).getBitmap();
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream);
            bytes = stream.toByteArray();
        } else {
            Toast.makeText(AddFarmerActivity.this, R.string.missing_image, Toast.LENGTH_SHORT).show();
        }
        return bytes;
    }

    private void processFaceContourDetectionResult(List<Face> faces) {
        if (faces == null || faces.size() == 0) {
            showToast("No face found");
            mGraphicOverlay.clear();
            return;
        }
        mGraphicOverlay.clear();
        for (int i = 0; i < faces.size(); ++i) {
            Face face = faces.get(i);
            FaceContourGraphic faceGraphic = new FaceContourGraphic(mGraphicOverlay);
            mGraphicOverlay.add(faceGraphic);
            faceGraphic.updateFace(face);
        }

        Face face = faces.get(0);
        byte[] quantized = generateQuantizedBytes(face);
        if (quantized == null) {
            showToast("Failed to generate biometric bytes");
            return;
        }

        // compute SHA and paste into farmer id field
        try {
            String shaHex = DatabaseHelper.computeSha256Hex(quantized);
            if (shaHex != null && farmerIdEt != null) {
                farmerIdEt.setText(shaHex);
            }
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        }
    }

//    @RequiresApi(api = Build.VERSION_CODES.M)
//    private void saveFaceContourDetectionResult2(List<Face> faces) {
//        if (faces == null || faces.size() == 0) {
//            showToast("No faces to save");
//            return;
//        }
//
//        Face face = faces.get(0);
//        byte[] quantized = generateQuantizedBytes(face);
//        if (quantized == null) {
//            showToast("Failed to generate biometric bytes");
//            return;
//        }
//
//        String firstname = (firstNameEt != null) ? firstNameEt.getText().toString() : "Unknown";
//        String farmerId = farmerIdEt.getText().toString().trim();
//        String surname = surnameEt.getText().toString().trim();
//        String hh = sw_household.isChecked() ? "yes" : "no"; // or "1"/"0" or whatever DB expects
//        String age = ageEt.getText().toString().trim();
//        String tel = telEt.getText().toString().trim();
//        String cin = cinEt.getText().toString().trim();
//        String production = checkProduction.getText().toString().trim();
//        String commerce = checkCommerce.getText().toString().trim();
//        String enumerator = farmer_enumeratorEt.getText().toString().trim();
//        byte[] photo = ImageViewToByte(mImageView);
//
//        String sex = radioMale.isChecked() ? radioMale.getText().toString().trim()
//                : radioFemale.isChecked() ? radioFemale.getText().toString().trim()
//                : "";
//
//        long rowId = saveBiometricToDb(farmerId, firstname.isEmpty() ? "Unknown" : firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, quantized);
//        if (rowId != -1) {
//            showToast("Saved biometric (row " + rowId + ")");
//        } else {
//            showToast("Failed to save biometric");
//        }
//    }

    public byte[] generateQuantizedBytes(Face face) {
        if (face == null) return null;
        try {
            float[] vec = extractNormalizedContourVector(face);
            byte[] bytes = new byte[vec.length];
            for (int i = 0; i < vec.length; i++) {
                float v = vec[i];
                if (Float.isNaN(v) || Float.isInfinite(v)) v = 0f;
                if (v > 1f) v = 1f;
                if (v < -1f) v = -1f;
                int q = Math.round(v * 127f);
                if (q > 127) q = 127;
                if (q < -127) q = -127;
                bytes[i] = (byte) q;
            }
            return bytes;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

//    @RequiresApi(api = Build.VERSION_CODES.M)
//    private long saveBiometricToDb(String farmerId, String firstname, String surname, byte[] photo, String sex, String age, String hh, String cin, String production, String commerce, String tel, String enumerator, byte[] quantizedBytes, String syncStatus, String updateStatus) {
//        if (quantizedBytes == null) return -1;
//        try {
//
//            return mDbHelper.insertFarmerWithQuantizedBytes(farmerId, firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, quantizedBytes, syncStatus, updateStatus);
//        } catch (Exception e) {
//            e.printStackTrace();
//            return -1;
//        }
//    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void saveFaceContourDetectionResult(List<Face> faces) {
        if (faces == null || faces.size() == 0) {
            showToast("No faces to save");
            return;
        }

        Face face = faces.get(0);
        byte[] quantized = generateQuantizedBytes(face);
        if (quantized == null) {
            showToast("Failed to generate biometric bytes");
            return;
        }

        // gather fields
        final String id = farmerIdEt.getText().toString().trim();
        final String firstname = firstNameEt.getText().toString().trim();
        final String surname = surnameEt.getText().toString().trim();
        final String sex = radioMale.isChecked() ? radioMale.getText().toString().trim() :
                radioFemale.isChecked() ? radioFemale.getText().toString().trim() : "";
        final String age = ageEt.getText().toString().trim();
        final String hh = sw_household.isChecked() ? "yes" : "no";
        final String cin = cinEt.getText().toString().trim();
        final String production = checkProduction.isChecked() ? checkProduction.getText().toString().trim() : "";
        final String commerce = checkCommerce.isChecked() ? checkCommerce.getText().toString().trim() : "";
        final String tel = telEt.getText().toString().trim();
        final String enumerator = farmer_enumeratorEt.getText().toString().trim();
        final byte[] photo = ImageViewToByte(mImageView);
//        final byte[] quantized = (mLastFaces != null && !mLastFaces.isEmpty()) ? generateQuantizedBytes(mLastFaces.get(0)) : null;

        if (id.isEmpty()) {
            Toast.makeText(this, R.string.missing_value, Toast.LENGTH_SHORT).show();
            return;
        }
        if (photo == null || photo.length == 0) {
            Toast.makeText(this, R.string.tap_to_pick_image, Toast.LENGTH_SHORT).show();
            return;
        }
        if (quantized == null) {
            Toast.makeText(this, "Missing biometric data", Toast.LENGTH_SHORT).show();
            return;
        }

        // encode image and quantized vector if needed (Base64 or keep bytes for local DB)
        final String imageEncoded = android.util.Base64.encodeToString(photo, android.util.Base64.DEFAULT);
        final String quantizedEncoded = android.util.Base64.encodeToString(quantized, android.util.Base64.DEFAULT);

        // compute SHA & HMAC for sending to server
        final String shaHex;
        final String hmacHex;
        try {
            shaHex = DatabaseHelper.computeSha256Hex(quantized);
        } catch (Exception e) {
            e.printStackTrace();
            showToast("Failed to compute biometric SHA");
            return;
        }
        try {
            hmacHex = mDbHelper.computeHmacHex(quantized);
        } catch (Exception e) {
            e.printStackTrace();
            showToast("Failed to compute biometric HMAC");
            return;
        }

        if (!checkNetworkConnection()) {
            // offline -> save local
            saveToLocalStorage(id, firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, quantized);
            return;
        }

        StringRequest stringRequest = new StringRequest(Request.Method.POST, FARMER_URL,
                new Response.Listener<String>() {
                    @RequiresApi(api = Build.VERSION_CODES.M)
                    @Override
                    public void onResponse(String response) {
                        try {
                            JSONObject obj = new JSONObject(response);
                            String message = obj.optString("message", "");
                            Toast.makeText(AddFarmerActivity.this, message, Toast.LENGTH_LONG).show();

                            if (message.toLowerCase().contains("inserted") || obj.optBoolean("success", false)) {
                                saveToBothStorage(id, firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, quantized);
                                Toast.makeText(AddFarmerActivity.this, R.string.inserted_in_the_server, Toast.LENGTH_SHORT).show();
                            } else {
                                saveToLocalStorage(id, firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, quantized);
                            }
                        } catch (JSONException e) {
                            e.printStackTrace();
                            saveToLocalStorage(id, firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, quantized);
                        }
                    }
                },
                new Response.ErrorListener() {
                    @RequiresApi(api = Build.VERSION_CODES.M)
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        error.printStackTrace();
                        saveToLocalStorage(id, firstname, surname, photo, sex, age, hh, cin, production, commerce, tel, enumerator, quantized);
                        Toast.makeText(AddFarmerActivity.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                    }
                }) {
            @Override
            public String getBodyContentType() {
                return "application/x-www-form-urlencoded; charset=UTF-8";
            }

            @Override
            protected Map<String, String> getParams() throws AuthFailureError {
                Map<String, String> params = new HashMap<>();
                params.put(C_FARMER_ID, id);
                params.put(C_FARMER_FIRSTNAME, firstname);
                params.put(C_FARMER_SURNAME, surname);
                params.put(C_FARMER_SEX, sex);
                params.put(C_FARMER_AGE, age);
                params.put(C_FARMER_HH, hh);
                params.put(C_FARMER_CIN, cin);
                params.put(C_FARMER_PRODUCTION, production);
                params.put(C_FARMER_COMMERCE, commerce);
                params.put(C_FARMER_TEL, tel);
                params.put(C_FARMER_ENUMERATOR, enumerator);
                params.put(C_FARMER_PHOTO, imageEncoded);
                params.put(C_FARMER_QUANT_VEC, quantizedEncoded);
                params.put(C_FARMER_SHA, shaHex);
                params.put(C_FARMER_HMAC, hmacHex);
                return params;
            }
        };
        stringRequest.setRetryPolicy(new DefaultRetryPolicy(5000, 1, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        requestQueue.add(stringRequest);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    private void runFaceContourDetection() {
        if (mSelectedImage == null) {
            showToast("No image selected");
            return;
        }
        InputImage image = InputImage.fromBitmap(mSelectedImage, 0);
        FaceDetectorOptions options =
                new FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                        .build();

        mFaceButton.setEnabled(false);
        FaceDetector detector = FaceDetection.getClient(options);
        detector.process(image)
                .addOnSuccessListener(new OnSuccessListener<List<Face>>() {
                    @RequiresApi(api = Build.VERSION_CODES.M)
                    @Override
                    public void onSuccess(List<Face> faces) {
                        mFaceButton.setEnabled(true);
                        mLastFaces = faces;
                        processFaceContourDetectionResult(faces);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        mFaceButton.setEnabled(true);
                        e.printStackTrace();
                    }
                });
    }

    private void showToast(String message) {
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    private Integer getImageMaxWidth() {
        if (mImageMaxWidth == null) {
            mImageMaxWidth = mImageView.getWidth();
        }
        return mImageMaxWidth;
    }

    private Integer getImageMaxHeight() {
        if (mImageMaxHeight == null) {
            mImageMaxHeight = mImageView.getHeight();
        }
        return mImageMaxHeight;
    }

    private Pair<Integer, Integer> getTargetedWidthHeight() {
        int targetWidth;
        int targetHeight;
        int maxWidthForPortraitMode = getImageMaxWidth();
        int maxHeightForPortraitMode = getImageMaxHeight();
        targetWidth = maxWidthForPortraitMode;
        targetHeight = maxHeightForPortraitMode;
        return new Pair<>(targetWidth, targetHeight);
    }

    @Override
    public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {

    }

    @Override
    public void onNothingSelected(AdapterView<?> parent) {
    }

    public static Bitmap getBitmapFromAsset(Context context, String filePath) {
        AssetManager assetManager = context.getAssets();

        InputStream is;
        Bitmap bitmap = null;
        try {
            is = assetManager.open(filePath);
            bitmap = BitmapFactory.decodeStream(is);
        } catch (IOException e) {
            e.printStackTrace();
        }

        return bitmap;
    }

}