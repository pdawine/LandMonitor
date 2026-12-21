package com.google.codelab.mlkit;


import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_OK;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_OK;
import static com.google.codelab.mlkit.urlHelper.ROW_USER;
import static com.google.codelab.mlkit.urlHelper.SIGN_URL;
import static com.google.codelab.mlkit.urlHelper.UPDATE_USER_URL;
import static com.google.codelab.mlkit.urlHelper.URL_USER;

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
import com.google.codelab.mlkit.databinding.ActivityListUserBinding;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ListUserActivity extends DrawerBaseActivity {
    public static final String TAG = ListUserActivity.class.getSimpleName();
    
    FloatingActionButton fab;
    RecyclerView mRecyclerView;
    DatabaseHelper databaseHelper;

    // variable for our adapter class and array list
    private ModelUserHolder adapter;
    private ArrayList<ModelUser> arrayList;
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

    ActivityListUserBinding activityListUserBinding;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        activityListUserBinding = ActivityListUserBinding.inflate(getLayoutInflater());
        setContentView(activityListUserBinding.getRoot());
        allocateActivityTitle(getResources().getString(R.string.list_of_users));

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

        StringRequest stringRequest = new StringRequest(Request.Method.GET, ROW_USER,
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

        getAllData();
        fab = findViewById(R.id.addFabButton);

        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(ListUserActivity.this, RegisterUser.class);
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
                    AddUser();
                } else {
                    Toast.makeText(ListUserActivity.this, R.string.check_your_internet_connection,
                            Toast.LENGTH_LONG).show();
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

                                SQLiteDatabase db = databaseHelper.getWritableDatabase();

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
                        Toast.makeText(ListUserActivity.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                    }
                });
        //adding our string request to queue
        Volley.newRequestQueue(this).add(stringRequest);
    }

    private void saveCloud(Boolean isConnected) {
        if (isConnected) {
            Toast.makeText(ListUserActivity.this, R.string.internet_access, Toast.LENGTH_SHORT).show();
            prepareCloud();
            prepareUpdate();
        } else {
            Toast.makeText(ListUserActivity.this, R.string.no_internet, Toast.LENGTH_SHORT).show();
        }
    }

    private void prepareCloud() {
        // query for select all info in database
        String selectQuery = "SELECT * FROM tbl_user";

        SQLiteDatabase database = databaseHelper.getWritableDatabase();
        try(Cursor cursor = database.rawQuery(selectQuery,null)) {
            if(cursor.moveToNext()) {
                do {
                    String email = cursor.getString(0);
                    String fullname = cursor.getString(1);
                    String group_user = cursor.getString(2);
                    String password = cursor.getString(3);
                    byte[] byteImg = cursor.getBlob(4);
                    String register_signature = Base64.encodeToString(byteImg,Base64.DEFAULT);
                    String created_on = cursor.getString(5);
                    String last_updated = cursor.getString(6);
                    String isCurrentUser = cursor.getString(7);
                    String isBilledUser = cursor.getString(8);
                    String sync_status = cursor.getString(9);
                    String update_status = cursor.getString(10);

                    if (sync_status.equals(String.valueOf(SYNC_STATUS_FAILED))) {
                        // creating a new variable for our request queue
                        RequestQueue queue = Volley.newRequestQueue(ListUserActivity.this);

                        StringRequest stringRequest = new StringRequest(Request.Method.POST, SIGN_URL,
                                new Response.Listener<String>() {
                                    @Override
                                    public void onResponse(String response) {
                                        try {
                                            JSONObject jsonObject = new JSONObject(response);
                                            String message = jsonObject.getString("message");
                                            if (message.equals("User registered successfully")) {
                                                // update sync_status in tbl_user
                                                databaseHelper.updateLocalDatabase3(email, String.valueOf(SYNC_STATUS_OK));
                                                Toast.makeText(ListUserActivity.this, R.string.data_are_synced, Toast.LENGTH_SHORT).show();
                                                // update user interface
                                                startActivity(new Intent(ListUserActivity.this, ListUserActivity.class));
                                            }
                                        } catch (JSONException e) {
                                            e.printStackTrace();
                                        }
                                    }
                                }, new Response.ErrorListener() {
                            @Override
                            public void onErrorResponse(VolleyError error) {
                                Toast.makeText(ListUserActivity.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                            }
                        }) {
                            @Override
                            protected Map<String, String> getParams() throws AuthFailureError {
                                Map<String, String> params = new HashMap<>();
                                params.put("email", email);
                                params.put("fullname", fullname);
                                params.put("group_user", group_user);
                                params.put("password", password);
                                params.put("register_signature", register_signature);
                                params.put("created_on", created_on);
                                params.put("last_updated", last_updated);
                                params.put("isCurrentUser", isCurrentUser);
                                params.put("isBilledUser", isBilledUser);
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
        String selectQuery = "SELECT * FROM tbl_user" ;
        SQLiteDatabase database = databaseHelper.getWritableDatabase();
        try(Cursor cursor = database.rawQuery(selectQuery,null)) {
            if(cursor.moveToNext()){
                do {
                    String email = cursor.getString(0);
                    String fullname = cursor.getString(1);
                    String group_user = cursor.getString(2);
                    String password = cursor.getString(3);
                    byte[] byteImg = cursor.getBlob(4);
                    String register_signature = Base64.encodeToString(byteImg,Base64.DEFAULT);
                    String created_on = cursor.getString(5);
                    String last_updated = cursor.getString(6);
                    String isCurrentUser = cursor.getString(7);
                    String isBilledUser = cursor.getString(8);
                    String sync_status = cursor.getString(9);
                    String update_status = cursor.getString(10);

                    if (update_status.equals(String.valueOf(UPDATE_STATUS_FAILED))) {
                        // creating a new variable for our request queue
                        RequestQueue queue = Volley.newRequestQueue(ListUserActivity.this);

                        StringRequest stringRequest = new StringRequest(Request.Method.POST, UPDATE_USER_URL,
                                new Response.Listener<String>() {
                                    @Override
                                    public void onResponse(String response) {
                                        try {
                                            JSONObject jsonObject = new JSONObject(response);
                                            String message = jsonObject.getString("message");
                                            if (message.equals("updated in the server!")) {
                                                // update update_status in tbl_user
                                                databaseHelper.updateLocalDatabase3U(email, String.valueOf(UPDATE_STATUS_OK));
                                                Toast.makeText(ListUserActivity.this, R.string.data_are_synced, Toast.LENGTH_SHORT).show();
                                                // update user interface
                                                startActivity(new Intent(ListUserActivity.this, ListUserActivity.class));
                                            }
                                        } catch (JSONException e) {
                                            e.printStackTrace();
                                        }
                                    }
                                }, new Response.ErrorListener() {
                            @Override
                            public void onErrorResponse(VolleyError error) {
                                Toast.makeText(ListUserActivity.this, R.string.waiting_response_from_the_server, Toast.LENGTH_LONG).show();
                            }
                        }) {
                            @Override
                            protected Map<String, String> getParams() throws AuthFailureError {
                                Map<String, String> params = new HashMap<>();
                                params.put("email", email);
                                params.put("fullname", fullname);
                                params.put("group_user", group_user);
                                params.put("password", password);
                                params.put("register_signature", register_signature);
                                params.put("created_on", created_on);
                                params.put("last_updated", last_updated);
                                params.put("isCurrentUser", isCurrentUser);
                                params.put("isBilledUser", isBilledUser);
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
        ArrayList<ModelUser> filteredList = new ArrayList<>();
        // running a for loop to compare elements.
        for (ModelUser item : arrayList) {
            // checking if the entered string matched with any item of our recycler view.
            if (item.getFullname().toLowerCase().contains(text.toLowerCase())) {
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

    private void getAllData (){
        arrayList = new ArrayList<ModelUser>();
        // query for select all info in database
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        try(Cursor cursor = db.rawQuery("SELECT * FROM tbl_user", null)){
            if(cursor.moveToNext()){
                do {
                    String email = cursor.getString(0);
                    String fullname = cursor.getString(1);
                    String group_user = cursor.getString(2);
                    String password = cursor.getString(3);
                    byte[] register_signature  = cursor.getBlob(4);
                    String created_on = cursor.getString(5);
                    String last_updated = cursor.getString(6);
                    String isCurrentUser = cursor.getString(7);
                    String isBilledUser = cursor.getString(8);
                    String sync_status = cursor.getString(9);
                    String update_status = cursor.getString(10);

                    arrayList.add(new ModelUser(email, fullname, group_user, password, register_signature,
                            created_on, last_updated, isCurrentUser, isBilledUser, sync_status, update_status ));
                } while (cursor.moveToNext());
            }
            db.close();
//         initializing our adapter class.
            adapter = new ModelUserHolder(ListUserActivity.this, arrayList);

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