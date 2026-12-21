package com.google.codelab.mlkit;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.codelab.mlkit.databinding.ActivityAboutUsBinding;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.SimpleDateFormat;

public class AboutUs extends DrawerBaseActivity {
    ActivityAboutUsBinding activityAboutUsBinding;
    private ImageView btnCloud;
    private TextView tv_rows;
    DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        activityAboutUsBinding = ActivityAboutUsBinding.inflate(getLayoutInflater());
        setContentView(activityAboutUsBinding.getRoot());
        allocateActivityTitle(getResources().getString(R.string.about_us));

        btnCloud = findViewById(R.id.btnCloud);
        tv_rows = findViewById(R.id.tv_rows);

        btnCloud.setImageResource(R.drawable.ic_about);
        tv_rows.setVisibility(View.INVISIBLE);

        // Initialize and assign variable
        databaseHelper = new DatabaseHelper(this);
        BottomNavigationView bottomNavigationView=findViewById(R.id.bottom_navigation);

        Menu menu = bottomNavigationView.getMenu();
        MenuItem farmersItem = menu.findItem(R.id.farmer); // products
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
    }

}