package com.google.codelab.mlkit;

import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_OK;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_OK;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ModelFarmerHolder extends RecyclerView.Adapter<ModelFarmerHolder.Holder> {

    // creating a variable for array list and context.
    private Context context;
    private ArrayList<ModelFarmer> arrayList;
    DatabaseHelper databaseHelper;


    // creating a constructor for our variables.
    public ModelFarmerHolder(Context context, ArrayList<ModelFarmer> arrayList) {
        this.context = context;
        this.arrayList = arrayList;
        databaseHelper = new DatabaseHelper(context);
    }

    // method for filtering our recyclerview items.
    public void filterList(ArrayList<ModelFarmer> filteredList) {
        // below line is to add our filtered
        // list in our course array list.
        arrayList = filteredList;
        // below line is to notify our adapter
        // as change in recycler view data.
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.farmer_row, parent,false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, @SuppressLint("RecyclerView") final int position) {
        ModelFarmer modelFarmer = arrayList.get(position);
        // get for view
        final String farmer_id = modelFarmer.getFarmer_id();
        final String farmer_firstname = modelFarmer.getFarmer_firstname();
        final String farmer_surname = modelFarmer.getFarmer_surname();
        final byte[] farmer_photo = modelFarmer.getFarmer_photo();
        final Bitmap bitmap = BitmapFactory.decodeByteArray(farmer_photo,0, farmer_photo.length);
        final String farmer_sex = modelFarmer.getFarmer_sex();
        final String farmer_age = modelFarmer.getFarmer_age();
        final String farmer_hh = modelFarmer.getFarmer_hh();
        final String farmer_cin = modelFarmer.getFarmer_cin();
        final String farmer_production = modelFarmer.getFarmer_production();
        final String farmer_commerce = modelFarmer.getFarmer_commerce();
        final String farmer_tel = modelFarmer.getFarmer_tel();
        final String quantized_vec = modelFarmer.getQuantized_vec();
        final String biometric_sha = modelFarmer.getBiometric_sha();
        final String biometric_hmac = modelFarmer.getBiometric_hmac();
        final String farmer_enumerator = modelFarmer.getFarmer_enumerator();
        final String farmer_created_at = modelFarmer.getFarmer_created_at();
        final String farmer_updated_at = modelFarmer.getFarmer_updated_at();
        final String farmer_sync_status = modelFarmer.getFarmer_sync_status();
        final String farmer_update_status = modelFarmer.getFarmer_update_status();
        final String sync_status = arrayList.get(position).getFarmer_sync_status();
        final String update_status = arrayList.get(position).getFarmer_update_status();

//        SQLiteDatabase db = new DatabaseHelper(context).getWritableDatabase();
        databaseHelper = new DatabaseHelper(context);

        // set for views
        holder.profileIv.setImageBitmap(bitmap);
        holder.name.setText(farmer_firstname + " " + farmer_surname);
        holder.cin.setText(farmer_cin);
        holder.tel.setText(farmer_tel);

        if (sync_status.equals(String.valueOf(SYNC_STATUS_OK))) {
            holder.Sync_Status.setImageResource(R.drawable.ic_check);
        } else {
            holder.Sync_Status.setImageResource(R.drawable.ic_sync);
        }

        if (update_status.equals(String.valueOf(UPDATE_STATUS_OK))) {
            holder.editButton.setImageResource(R.drawable.ic_edits);
        } else if (update_status.equals(String.valueOf(UPDATE_STATUS_FAILED))) {
            holder.editButton.setImageResource(R.drawable.ic_update);
        }

        holder.editButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                editDialog(farmer_id, farmer_firstname, farmer_surname, farmer_photo, farmer_sex, farmer_age, farmer_hh,
                        farmer_cin, farmer_production, farmer_commerce, farmer_tel, quantized_vec, biometric_sha, biometric_hmac,
                        farmer_enumerator, farmer_created_at, farmer_updated_at, farmer_sync_status, farmer_update_status
                );
            }
        });
        holder.deleteButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AlertDialog.Builder builder = new AlertDialog.Builder(context);
                builder.setTitle(R.string.delete);
                builder.setMessage(R.string.are_you_sure_you_want_to_delete);
                builder.setCancelable(false);
                builder.setIcon(R.drawable.ic_del);

                builder.setPositiveButton(R.string.yes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        databaseHelper.deleteFarmerById(farmer_id);
                        arrayList.remove(position);
                        notifyDataSetChanged();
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
    }

    public boolean checkNetworkConnection() {
        ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
        return networkInfo != null && networkInfo.isConnected();
    }

    private void editDialog( String farmer_id, String farmer_firstname, String farmer_surname, byte[] farmer_photo, String farmer_sex, String farmer_age, String farmer_hh, String farmer_cin, String farmer_production, String farmer_commerce, String farmer_tel, String quantized_vec, String biometric_sha, String biometric_hmac, String farmer_enumerator, String farmer_created_at, String farmer_updated_at, String farmer_sync_status, String farmer_update_status) {

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(R.string.update);
        builder.setMessage(R.string.are_you_sure_you_want_to_update);
        builder.setCancelable(false);
        builder.setIcon(R.drawable.ic_edit);

        builder.setPositiveButton(R.string.yes, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                Intent intent = new Intent(context, EditFarmerActivity.class);

                intent.putExtra("FARMER_ID",farmer_id);
                intent.putExtra("FARMER_FIRSTNAME",farmer_firstname);
                intent.putExtra("FARMER_SURNAME",farmer_surname);
                intent.putExtra("FARMER_PHOTO",farmer_photo);
                intent.putExtra("FARMER_SEX",farmer_sex);
                intent.putExtra("FARMER_AGE",farmer_age);
                intent.putExtra("FARMER_HH",farmer_hh);
                intent.putExtra("FARMER_CIN",farmer_cin);
                intent.putExtra("FARMER_PRODUCTION",farmer_production);
                intent.putExtra("FARMER_COMMERCE",farmer_commerce);
                intent.putExtra("FARMER_TEL",farmer_tel);
                intent.putExtra("QUANTIZED_VEC",quantized_vec);
                intent.putExtra("BIOMETRIC_SHA",biometric_sha);
                intent.putExtra("BIOMETRIC_HMAC",biometric_hmac);
                intent.putExtra("FARMER_ENUMERATOR",farmer_enumerator);
                intent.putExtra("FARMER_CREATED_AT",farmer_created_at);
                intent.putExtra("FARMER_UPDATED_AT",farmer_updated_at);
                intent.putExtra("FARMER_SYNC_STATUS",farmer_sync_status);
                intent.putExtra("FARMER_UPDATE_STATUS",farmer_update_status);
                intent.putExtra("editMode", true);
                context.startActivity(intent);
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

    @Override
    public int getItemCount() {
        return arrayList.size();
    }

    class Holder extends RecyclerView.ViewHolder {
        ImageView profileIv, Sync_Status;
        TextView name, cin, tel;
        ImageButton editButton, deleteButton;

        public Holder(@NonNull View itemView) {
            super(itemView);
            Sync_Status = (ImageView) itemView.findViewById(R.id.imgSync);
            profileIv = itemView.findViewById(R.id.profileIv);
            name = itemView.findViewById(R.id.name);
            cin = itemView.findViewById(R.id.cin);
            tel = itemView.findViewById(R.id.phone);
            editButton = itemView.findViewById(R.id.editBtn);
            deleteButton = itemView.findViewById(R.id.editDel);
        }
    }
}