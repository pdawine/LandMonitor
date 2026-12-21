package com.google.codelab.mlkit;


import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_AGE;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_CIN;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_COMMERCE;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_CREATED_AT;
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
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_SYNC_STATUS;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_TEL;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_UPDATED_AT;
import static com.google.codelab.mlkit.DatabaseHelper.C_FARMER_UPDATE_STATUS;
import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_OK;
import static com.google.codelab.mlkit.DatabaseHelper.TABLE_BUILDING;
import static com.google.codelab.mlkit.DatabaseHelper.TABLE_FARMER;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_OK;
import static com.google.codelab.mlkit.urlHelper.FARMER_URL;
import static com.google.codelab.mlkit.urlHelper.ROW_FARMER;
import static com.google.codelab.mlkit.urlHelper.UPDATE_FARMER_URL;
import static com.google.codelab.mlkit.urlHelper.URL_FARMER;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.util.Base64;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.codelab.mlkit.databinding.ActivityListFarmerBinding;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ListFarmerActivity extends DrawerBaseActivity {
    public static final String TAG = ListFarmerActivity.class.getSimpleName();

    FloatingActionButton fab;
    RecyclerView mRecyclerView;
    DatabaseHelper databaseHelper;

    // variable for our adapter class and array list
    private ModelFarmerHolder adapter;
    private ArrayList<ModelFarmer> arrayList;
    private ImageView btnCloud;
    private ProgressBar progressBar;
    private TextView tv_rows;
    private String email_signed;

    /**
     * Observer for internet connectivity status live-data
     */
    private final Observer<Boolean> activeNetworkStateObserver = new Observer<Boolean>() {
        @Override
        public void onChanged(Boolean isConnected) {
            saveCloud(isConnected);
        }
    };

    ActivityListFarmerBinding activityListFarmerBinding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        activityListFarmerBinding = ActivityListFarmerBinding.inflate(getLayoutInflater());
        setContentView(activityListFarmerBinding.getRoot());
        allocateActivityTitle(getResources().getString(R.string.list_of_farmers));

        // Initialize and assign variable
        tv_rows = findViewById(R.id.tv_rows);
        databaseHelper = new DatabaseHelper(this);
        BottomNavigationView bottomNavigationView=findViewById(R.id.bottom_navigation);

        Menu menu = bottomNavigationView.getMenu();
        MenuItem farmersItem = menu.findItem(R.id.farmer); // products
        bottomNavigationView.setSelectedItemId(R.id.farmer); // Set Home selected
        MenuItem parcelsItem = menu.findItem(R.id.parcel); // sales
        MenuItem buildingsItem = menu.findItem(R.id.building); // invoices

        // Set the title dynamically
        farmersItem.setTitle(getResources().getString(R.string.farmers) + "[" + databaseHelper.nbFarmer() + "]");
        parcelsItem.setTitle(getResources().getString(R.string.parcels) + "[" + databaseHelper.nbParcel() + "]");
        buildingsItem.setTitle(getResources().getString(R.string.buildings) + "[" + databaseHelper.nbBuilding() + "]");

        // Perform item selected listener
        bottomNavigationView.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {

                switch(item.getItemId()) {
                    case R.id.farmer:
                        // Update menu item title
                        menu.findItem(R.id.farmer).setTitle(getResources().getString(R.string.farmers) + "[" + databaseHelper.nbFarmer() + "]");
                        startActivity(new Intent(getApplicationContext(), ListFarmerActivity.class));
                        overridePendingTransition(0,0);
                        return true;
                    case R.id.parcel:
                        menu.findItem(R.id.parcel).setTitle(getResources().getString(R.string.parcels) + "[" + databaseHelper.nbParcel() + "]");
                        startActivity(new Intent(getApplicationContext(), ListParcelActivity.class));
                        overridePendingTransition(0,0);
                        return true;
                    case R.id.building:
                        menu.findItem(R.id.building).setTitle(getResources().getString(R.string.buildings) + "[" + databaseHelper.nbBuilding() + "]");
                        startActivity(new Intent(getApplicationContext(), ListBuildingActivity.class));
                        overridePendingTransition(0,0);
                        return true;
                }
                return false;
            }
        });

        NetworkStateManager.getInstance().getNetworkConnectivityStatus()
                .observe(this, activeNetworkStateObserver);

        StringRequest stringRequest = new StringRequest(Request.Method.GET, ROW_FARMER,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        try {
                            //converting the string to json array object
                            JSONArray array = new JSONArray(response);

                            //converting the string to json array object
                            JSONObject result = array.getJSONObject(0);
                            String row = result.getString("rowcount");
                            tv_rows.setText(row);

                        } catch (JSONException e) {
                            e.printStackTrace();
                        }
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                tv_rows.setText("?");
            }
        });
        //adding our string request to queue
        Volley.newRequestQueue(this).add(stringRequest);

        mRecyclerView = findViewById(R.id.recyclerView);
        databaseHelper = new DatabaseHelper(this);
        btnCloud = findViewById(R.id.btnCloud);
        progressBar = findViewById(R.id.progressBar);

        fab = findViewById(R.id.addFabButton);

        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(ListFarmerActivity.this, AddFarmerActivity.class);
                intent.putExtra("editMode", false);
                startActivity(intent);
            }
        });
        btnCloud.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ConnectivityManager manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkInfo networkInfo = manager.getActiveNetworkInfo();
                if(networkInfo != null && networkInfo.isConnected()){
                    AddProduct();
                } else {
                    Toast.makeText(ListFarmerActivity.this, R.string.check_your_internet_connection,
                            Toast.LENGTH_LONG).show();
                }
            }
        });

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            userID = user.getUid();
            reference = FirebaseDatabase.getInstance().getReference("Users");
            reference.child(userID).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    User userProfile = snapshot.getValue(User.class);
                    if(userProfile != null) {
                        email_signed = userProfile.email;
                        getAllData(email_signed);
                    } else {
                        Toast.makeText(ListFarmerActivity.this,R.string.failed_to_retrieve_profile, Toast.LENGTH_LONG).show();
                    }
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(ListFarmerActivity.this, R.string.user_profile_not_retrieved,
                            Toast.LENGTH_LONG).show();
                }
            });
        } else {
            email_signed = databaseHelper.userEmail();
            getAllData(email_signed);
        }
    }

    private void AddProduct() {
        progressBar.setVisibility(View.VISIBLE);
        StringRequest stringRequest = new StringRequest(Request.Method.GET, URL_FARMER,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        try {
                            //converting the string to json array object
                            JSONArray array = new JSONArray(response);

                            //traversing through all the object
                            for (int i = 0; i < array.length(); i++) {

                                //getting category object from json array
                                JSONObject farmer = array.getJSONObject(i);

                                // adding farmer to farmer list
                                String farmer_id = farmer.getString("farmer_id");
                                String farmer_firstname = farmer.getString("farmer_firstname");
                                String farmer_surname = farmer.getString("farmer_surname");
                                byte[]  farmer_photo = Base64.decode(farmer.getString("product_image"), Base64.DEFAULT);
                                String farmer_sex = farmer.getString("farmer_sex");
                                String farmer_age = farmer.getString("farmer_age");
                                String farmer_hh = farmer.getString("farmer_hh");
                                String farmer_cin = farmer.getString("farmer_cin");
                                String farmer_production = farmer.getString("farmer_production");
                                String farmer_commerce = farmer.getString("farmer_commerce");
                                String farmer_tel = farmer.getString("farmer_tel");
                                String quantized_vector = farmer.getString("quantized_vector");
                                String biometric_sha = farmer.getString("biometric_sha");
                                String biometric_hmac = farmer.getString("biometric_hmac");
                                String farmer_enumerator = farmer.getString("farmer_enumerator");
                                String farmer_created_at = farmer.getString("farmer_created_at");
                                String farmer_updated_at = farmer.getString("farmer_updated_at");

                                SQLiteDatabase db = databaseHelper.getWritableDatabase();

                                ContentValues newValues = new ContentValues();
                                newValues.put(C_FARMER_ID, farmer_id);
                                newValues.put(C_FARMER_FIRSTNAME, farmer_firstname);
                                newValues.put(C_FARMER_SURNAME, farmer_surname);
                                newValues.put(C_FARMER_PHOTO, farmer_photo);
                                newValues.put(C_FARMER_SEX, farmer_sex);
                                newValues.put(C_FARMER_AGE, farmer_age);
                                newValues.put(C_FARMER_HH, farmer_hh);
                                newValues.put(C_FARMER_CIN, farmer_cin);
                                newValues.put(C_FARMER_PRODUCTION, farmer_production);
                                newValues.put(C_FARMER_COMMERCE, farmer_commerce);
                                newValues.put(C_FARMER_TEL, farmer_tel);
                                newValues.put(C_FARMER_QUANT_VEC, quantized_vector);
                                newValues.put(C_FARMER_SHA, biometric_sha);
                                newValues.put(C_FARMER_HMAC, biometric_hmac);
                                newValues.put(C_FARMER_ENUMERATOR, farmer_enumerator);
                                newValues.put(C_FARMER_CREATED_AT, farmer_created_at);
                                newValues.put(C_FARMER_UPDATED_AT, farmer_updated_at);

                                newValues.put(C_FARMER_SYNC_STATUS, String.valueOf(SYNC_STATUS_OK));
                                newValues.put(C_FARMER_UPDATE_STATUS, String.valueOf(UPDATE_STATUS_OK));

                                long res = db.insertWithOnConflict(databaseHelper.TABLE_FARMER, null, newValues, SQLiteDatabase.CONFLICT_REPLACE);
                                db.close();
                            }
                            progressBar.setVisibility(View.GONE);
                            startActivity(new Intent(ListFarmerActivity.this, ListFarmerActivity.class));
                        } catch (JSONException e) {
                            e.printStackTrace();
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Toast.makeText(ListFarmerActivity.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                    }
                });
        //adding our string request to queue
        Volley.newRequestQueue(this).add(stringRequest);
    }

    private void saveCloud(Boolean isConnected) {
        if (isConnected) {
            Toast.makeText(ListFarmerActivity.this, R.string.internet_access, Toast.LENGTH_SHORT).show();
            prepareCloud();
            prepareUpdate();
        } else {
            Toast.makeText(ListFarmerActivity.this, R.string.no_internet, Toast.LENGTH_SHORT).show();
        }
    }

    private void prepareCloud() {
        // query for select all info in database
        String selectQuery = "SELECT * FROM " + TABLE_FARMER;

        SQLiteDatabase database = databaseHelper.getWritableDatabase();
        try(Cursor cursor = database.rawQuery(selectQuery,null)) {
            if(cursor.moveToNext()) {
                do {
                    String farmer_id = cursor.getString(0);
                    String farmer_firstname = cursor.getString(1);
                    String farmer_surname = cursor.getString(2);
                    byte[] byteImg = cursor.getBlob(3);
                    String farmer_photo = Base64.encodeToString(byteImg,Base64.DEFAULT);
                    String farmer_sex = cursor.getString(4);
                    String farmer_age = cursor.getString(5);
                    String farmer_hh = cursor.getString(6);
                    String farmer_cin = cursor.getString(7);
                    String farmer_production = cursor.getString(8);
                    String farmer_commerce = cursor.getString(9);
                    String farmer_tel = cursor.getString(10);
                    String quantized_vector = cursor.getString(11);
                    String biometric_sha = cursor.getString(12);
                    String biometric_hmac = cursor.getString(13);
                    String farmer_enumerator = cursor.getString(14);
                    String farmer_created_at = cursor.getString(15);
                    String farmer_updated_at = cursor.getString(16);

                    String farmer_sync_status = cursor.getString(17);
                    String farmer_update_status = cursor.getString(18);

                    if (farmer_sync_status.equals(String.valueOf(SYNC_STATUS_FAILED))) {
                        // creating a new variable for our request queue
                        RequestQueue queue = Volley.newRequestQueue(ListFarmerActivity.this);

                        StringRequest stringRequest = new StringRequest(Request.Method.POST, FARMER_URL,
                                new Response.Listener<String>() {
                                    @Override
                                    public void onResponse(String response) {
                                        try {
                                            JSONObject jsonObject = new JSONObject(response);
                                            String message = jsonObject.getString("message");
                                            if (message.equals("inserted in the server!")) {
                                                // update sales_sync_status in tbl_sales
                                                databaseHelper.updateLocalDatabase(farmer_id, String.valueOf(SYNC_STATUS_OK));
                                                Toast.makeText(ListFarmerActivity.this, R.string.data_are_synced, Toast.LENGTH_SHORT).show();
                                                // update user interface
                                                startActivity(new Intent(ListFarmerActivity.this, ListFarmerActivity.class));
                                            }
                                        } catch (JSONException e) {
                                            e.printStackTrace();
                                        }
                                    }
                                }, new Response.ErrorListener() {
                            @Override
                            public void onErrorResponse(VolleyError error) {
                                Toast.makeText(ListFarmerActivity.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                            }
                        }) {
                            @Override
                            protected Map<String, String> getParams() throws AuthFailureError {
                                Map<String, String> params = new HashMap<>();
                                params.put(C_FARMER_ID, farmer_id);
                                params.put(C_FARMER_FIRSTNAME, farmer_firstname);
                                params.put(C_FARMER_SURNAME, farmer_surname);
                                params.put(C_FARMER_PHOTO, farmer_photo);
                                params.put(C_FARMER_SEX, farmer_sex);
                                params.put(C_FARMER_AGE, farmer_age);
                                params.put(C_FARMER_HH, farmer_hh);
                                params.put(C_FARMER_CIN, farmer_cin);
                                params.put(C_FARMER_PRODUCTION, farmer_production);
                                params.put(C_FARMER_COMMERCE, farmer_commerce);
                                params.put(C_FARMER_TEL, farmer_tel);
                                params.put(C_FARMER_QUANT_VEC, quantized_vector);
                                params.put(C_FARMER_SHA, biometric_sha);
                                params.put(C_FARMER_HMAC, biometric_hmac);
                                params.put(C_FARMER_ENUMERATOR, farmer_enumerator);
                                params.put(C_FARMER_CREATED_AT, farmer_created_at);
                                params.put(C_FARMER_UPDATED_AT, farmer_updated_at);
                                return params;
                            }
                        };
                        queue.add(stringRequest);
                    }
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void prepareUpdate() {
        // query for select all info in database
        String selectQuery = "SELECT * FROM " + TABLE_FARMER ;
        SQLiteDatabase database = databaseHelper.getWritableDatabase();
        try(Cursor cursor = database.rawQuery(selectQuery,null)) {
            if(cursor.moveToNext()){
                do {
                    String farmer_id = cursor.getString(0);
                    String farmer_firstname = cursor.getString(1);
                    String farmer_surname = cursor.getString(2);
                    byte[] byteImg = cursor.getBlob(3);
                    String farmer_photo = Base64.encodeToString(byteImg,Base64.DEFAULT);
                    String farmer_sex = cursor.getString(4);
                    String farmer_age = cursor.getString(5);
                    String farmer_hh = cursor.getString(6);
                    String farmer_cin = cursor.getString(7);
                    String farmer_production = cursor.getString(8);
                    String farmer_commerce = cursor.getString(9);
                    String farmer_tel = cursor.getString(10);
                    String quantized_vector = cursor.getString(11);
                    String biometric_sha = cursor.getString(12);
                    String biometric_hmac = cursor.getString(13);
                    String farmer_enumerator = cursor.getString(14);
                    String farmer_created_at = cursor.getString(15);
                    String farmer_updated_at = cursor.getString(16);

                    String farmer_sync_status = cursor.getString(17);
                    String farmer_update_status = cursor.getString(18);

                    if (farmer_update_status.equals(String.valueOf(UPDATE_STATUS_FAILED))) {
                        // creating a new variable for our request queue
                        RequestQueue queue = Volley.newRequestQueue(ListFarmerActivity.this);

                        StringRequest stringRequest = new StringRequest(Request.Method.POST, UPDATE_FARMER_URL,
                                new Response.Listener<String>() {
                                    @Override
                                    public void onResponse(String response) {
                                        try {
                                            JSONObject jsonObject = new JSONObject(response);
                                            String message = jsonObject.getString("message");
                                            if (message.equals("updated in the server!")) {
                                                // update farmer_update_status in farmer
                                                databaseHelper.updateLocalDatabase2U(farmer_id, String.valueOf(UPDATE_STATUS_OK));
                                                Toast.makeText(ListFarmerActivity.this, R.string.data_are_synced, Toast.LENGTH_SHORT).show();
                                                // update user interface
                                                startActivity(new Intent(ListFarmerActivity.this, ListFarmerActivity.class));
                                            }
                                        } catch (JSONException e) {
                                            e.printStackTrace();
                                        }
                                    }
                                }, new Response.ErrorListener() {
                            @Override
                            public void onErrorResponse(VolleyError error) {
                                Toast.makeText(ListFarmerActivity.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                            }
                        }) {
                            @Override
                            protected Map<String, String> getParams() throws AuthFailureError {
                                Map<String, String> params = new HashMap<>();
                                params.put(C_FARMER_ID, farmer_id);
                                params.put(C_FARMER_FIRSTNAME, farmer_firstname);
                                params.put(C_FARMER_SURNAME, farmer_surname);
                                params.put(C_FARMER_PHOTO, farmer_photo);
                                params.put(C_FARMER_SEX, farmer_sex);
                                params.put(C_FARMER_AGE, farmer_age);
                                params.put(C_FARMER_HH, farmer_hh);
                                params.put(C_FARMER_CIN, farmer_cin);
                                params.put(C_FARMER_PRODUCTION, farmer_production);
                                params.put(C_FARMER_COMMERCE, farmer_commerce);
                                params.put(C_FARMER_TEL, farmer_tel);
                                params.put(C_FARMER_QUANT_VEC, quantized_vector);
                                params.put(C_FARMER_SHA, biometric_sha);
                                params.put(C_FARMER_HMAC, biometric_hmac);
                                params.put(C_FARMER_ENUMERATOR, farmer_enumerator);
                                params.put(C_FARMER_CREATED_AT, farmer_created_at);
                                params.put(C_FARMER_UPDATED_AT, farmer_updated_at);
                                return params;
                            }
                        };
                        queue.add(stringRequest);
                    }
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // calling on create option menu layout to inflate our menu file.
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // below line is to get our inflater
        MenuInflater inflater = getMenuInflater();

        // inside inflater we are inflating our menu file.
        inflater.inflate(R.menu.search_menu, menu);

        // below line is to get our menu item.
        MenuItem searchItem = menu.findItem(R.id.actionSearch);

        // getting search view of our item.
        SearchView searchView = (SearchView) searchItem.getActionView();

        // below line is to call set on query text listener method.
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                // inside on query text change method we are
                // calling a method to filter our recycler view.
                filter(newText);
                return false;
            }
        });
        return true;
    }

    private void filter(String text) {
        // creating a new array list to filter our data.
        ArrayList<ModelFarmer> filteredList = new ArrayList<>();
        // running a for loop to compare elements.
        for (ModelFarmer item : arrayList) {
            // checking if the entered string matched with any item of our recycler view.
            if (item.getFarmer_firstname().toLowerCase().contains(text.toLowerCase()) ||
                    item.getFarmer_surname().toLowerCase().contains(text.toLowerCase()) ){
                // if the item is matched we are
                // adding it to our filtered list.
                filteredList.add(item);
            }
        }
        if (filteredList.isEmpty()) {
            // if no item is added in filtered list we are
            // displaying a toast message as no data found.
            Toast.makeText(this, R.string.no_data_found, Toast.LENGTH_SHORT).show();
        } else {
            // at last we are passing that filtered
            // list to our adapter class.
            adapter.filterList(filteredList);
        }
    }

    private void getAllData (String email_signed){
        arrayList = new ArrayList<ModelFarmer>();
        // query for select all info in database
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        try(Cursor cursor = db.rawQuery("SELECT * FROM farmer where farmer_enumerator = '" + email_signed + "' or farmer_enumerator = '' ", null)){
            if(cursor.moveToNext()){
                do {
                    String farmer_id = cursor.getString(0);
                    String farmer_firstname = cursor.getString(1);
                    String farmer_surname = cursor.getString(2);
                    byte[] farmer_photo = cursor.getBlob(3);
                    String farmer_sex = cursor.getString(4);
                    String farmer_age = cursor.getString(5);
                    String farmer_hh = cursor.getString(6);
                    String farmer_cin = cursor.getString(7);
                    String farmer_production = cursor.getString(8);
                    String farmer_commerce = cursor.getString(9);
                    String farmer_tel = cursor.getString(10);
                    String quantized_vector = cursor.getString(11);
                    String biometric_sha = cursor.getString(12);
                    String biometric_hmac = cursor.getString(13);
                    String farmer_enumerator = cursor.getString(14);
                    String farmer_created_at = cursor.getString(15);
                    String farmer_updated_at = cursor.getString(16);

                    String farmer_sync_status = cursor.getString(17);
                    String farmer_update_status = cursor.getString(18);

                    arrayList.add(new ModelFarmer(farmer_id, farmer_firstname, farmer_surname, farmer_photo, farmer_sex,
                            farmer_age, farmer_hh, farmer_cin, farmer_production, farmer_commerce, farmer_tel, quantized_vector, biometric_sha, biometric_hmac,
                            farmer_enumerator, farmer_created_at, farmer_updated_at, farmer_sync_status, farmer_update_status ));
                } while (cursor.moveToNext());
            }
            db.close();
//         initializing our adapter class.
            adapter = new ModelFarmerHolder(ListFarmerActivity.this, arrayList);

            // adding layout manager to our recycler view.
            LinearLayoutManager manager = new LinearLayoutManager(this);
            mRecyclerView.setHasFixedSize(true);

            // setting layout manager
            // to our recycler view.
            mRecyclerView.setLayoutManager(manager);

            // setting adapter to
            // our recycler view.
            mRecyclerView.setAdapter(adapter);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}