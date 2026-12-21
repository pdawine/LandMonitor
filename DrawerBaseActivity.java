package com.google.codelab.mlkit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.core.view.MenuItemCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
//import android.widget.Toolbar;

public class DrawerBaseActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    DrawerLayout drawerLayout;
    public DatabaseReference reference;
    public String userID;
    private DatabaseHelper sqliteDB;
    private TextView farmer, building, parcel;

    @Override
    public void setContentView(View view) {
        sqliteDB = new DatabaseHelper(this);

        drawerLayout = (DrawerLayout) getLayoutInflater().inflate(R.layout.activity_drawer_base, null);
        FrameLayout container = drawerLayout.findViewById(R.id.activityContainer);
        container.addView(view);
        super.setContentView(drawerLayout);

        Toolbar toolbar = findViewById(R.id.toolBar);
        setSupportActionBar(toolbar);
        NavigationView navigationView = findViewById(R.id.nav_view);

        try {
            farmer = (TextView) MenuItemCompat.getActionView(navigationView.getMenu().findItem(R.id.farmer_profile));
            parcel = (TextView) MenuItemCompat.getActionView(navigationView.getMenu().findItem(R.id.parcel_profile));
            building = (TextView) MenuItemCompat.getActionView(navigationView.getMenu().findItem(R.id.building_profile));
        } catch (Exception e) {
            e.printStackTrace();
        }

        navigationView.setNavigationItemSelectedListener(this);
        navigationView.setItemIconTintList(null);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawerLayout,toolbar,R.string.menu_drawer_open,R.string.menu_drawer_close);

        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        initializeCountDrawer();

        ConnectivityManager manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo networkInfo = manager.getActiveNetworkInfo();

        View headerView = navigationView.getHeaderView(0);
        TextView fullNameTextView = (TextView) headerView.findViewById(R.id.userSigned);
        TextView emailTextView = (TextView) headerView.findViewById(R.id.emailVerified);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            userID = user.getUid();
            reference = FirebaseDatabase.getInstance().getReference("Users");
            reference.child(userID).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    User userProfile = snapshot.getValue(User.class);
                    if(userProfile != null) {
                        String fullName = userProfile.fullName;
                        String email = userProfile.email;

                        fullNameTextView.setText(fullName);
                        emailTextView.setText(email);
                    } else {
                        Toast.makeText(DrawerBaseActivity.this,R.string.failed_to_retrieve_profile, Toast.LENGTH_LONG).show();
                    }
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(DrawerBaseActivity.this, R.string.user_profile_not_retrieved,
                            Toast.LENGTH_LONG).show();
                }
            });
        } else {
            fullNameTextView.setText(sqliteDB.userFullname());
            emailTextView.setText(sqliteDB.userEmail());
        }

    }

    private void initializeCountDrawer() {
        try {
            // table farmer
            farmer.setGravity(Gravity.CENTER_VERTICAL);
            farmer.setTypeface(null, Typeface.BOLD);
            farmer.setTextColor(getResources().getColor(R.color.teal_700));
            farmer.setText(String.valueOf(sqliteDB.nbFarmer()));

            // table parcel
            parcel.setGravity(Gravity.CENTER_VERTICAL);
            parcel.setTypeface(null, Typeface.BOLD);
            parcel.setTextColor(getResources().getColor(R.color.teal_700));
            parcel.setText(String.valueOf(sqliteDB.nbParcel()));

            // table building
            building.setGravity(Gravity.CENTER_VERTICAL);
            building.setTypeface(null, Typeface.BOLD);
            building.setTextColor(getResources().getColor(R.color.teal_700));
            building.setText(String.valueOf(sqliteDB.nbBuilding()));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // inflate menu from xml
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main_drawer_menu, menu);

        for (int i = 0; i < menu.size(); i++)
            menu.getItem(i).setVisible(false);

        return false;
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        drawerLayout.closeDrawer(GravityCompat.START);
        switch (item.getItemId()){

            case R.id.farmer_profile:
                startActivity(new Intent(this, ListFarmerActivity.class));
                break;
            case R.id.parcel_profile:
                startActivity(new Intent(this, ListParcelActivity.class));
                break;
            case R.id.building_profile:
                startActivity(new Intent(this, ListBuildingActivity.class));
                break;
            case R.id.aboutUs:
                startActivity(new Intent(this, AboutUs.class));
                break;
            case R.id.user_profile:
                startActivity(new Intent(this, ListUserActivity.class));
                break;
            case R.id.clickLogout:
                logout(this);
        }
        return false;
    }

    protected void allocateActivityTitle(String titleString) {
        if(getSupportActionBar() != null){
            getSupportActionBar().setTitle(titleString);
        }
    }

    private void logout(Activity activity){
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle(R.string.log_out);
        builder.setMessage(R.string.are_you_sure_logout);
        builder.setPositiveButton(R.string.yes, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                FirebaseAuth.getInstance().signOut();
                startActivity(new Intent(DrawerBaseActivity.this, MainActivity.class));
            }
        });
        builder.setNegativeButton(R.string.no, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                dialogInterface.dismiss();
            }
        });
        builder.show();
    }
}