package com.google.codelab.mlkit;

import static com.google.codelab.mlkit.DatabaseHelper.SYNC_STATUS_OK;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_FAILED;
import static com.google.codelab.mlkit.DatabaseHelper.UPDATE_STATUS_OK;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class ModelUserHolder extends RecyclerView.Adapter<ModelUserHolder.Holder> {

    // creating a variable for array list and context.
    private Context context;
    private ArrayList<ModelUser> arrayList;
    DatabaseHelper databaseHelper;

    // creating a constructor for our variables.
    public ModelUserHolder(Context context, ArrayList<ModelUser> arrayList) {
        this.context = context;
        this.arrayList = arrayList;
        databaseHelper = new DatabaseHelper(context);
    }

    // method for filtering our recyclerview items.
    public void filterList(ArrayList<ModelUser> filteredList) {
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
        View view = LayoutInflater.from(context).inflate(R.layout.user_row, parent,false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, @SuppressLint("RecyclerView") final int position) {
        ModelUser modelUser = arrayList.get(position);
        // get for view
        final String email = modelUser.getEmail();
        final String fullname = modelUser.getFullname();
        final String group_user = arrayList.get(position).getGroup_user();
        final String password = arrayList.get(position).getPassword();
        final byte[] register_signature = arrayList.get(position).getRegister_signature();
        final String created_on = arrayList.get(position).getCreated_on();
        final String sync_status = arrayList.get(position).getSync_status();
        final String update_status = arrayList.get(position).getUpdate_status();
        final String isCurrentUser = arrayList.get(position).getIsCurrentUser();

        // set for views
        holder.name.setText(fullname);
        holder.user_group.setText(group_user);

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

        if(!email.equals(databaseHelper.userEmail())) {
//            holder.itemView.setBackgroundColor(context.getResources().getColor(R.color.orange));
            holder.name.setTextColor(context.getResources().getColor(R.color.gray));
            holder.user_group.setTextColor(context.getResources().getColor(R.color.gray));
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if(email.equals(databaseHelper.userEmail())){
                    editDialog(email, fullname, group_user, password, register_signature, created_on, sync_status);
                } else {
                    Toast.makeText(context, R.string.update_permission_required, Toast.LENGTH_SHORT).show();
                }
            }
        });

    }

    private void editDialog( String email, String fullname, String group_user, String password, byte[] register_signature, String created_on, String sync_status ) {

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(R.string.update);
        builder.setMessage(R.string.are_you_sure_you_want_to_update);
        builder.setCancelable(false);
        builder.setIcon(R.drawable.ic_edit);

        builder.setPositiveButton(R.string.yes, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                Intent intent = new Intent(context, UpdateUser.class);
                intent.putExtra("EMAIL", email);
                intent.putExtra("FULLNAME", fullname);
                intent.putExtra("GROUP_USER", group_user);
                intent.putExtra("PASSWORD", password);
                intent.putExtra("REGISTER_SIGNATURE", register_signature);
                intent.putExtra("CREATED_ON", created_on);
                intent.putExtra("SYNC_STATUS", sync_status);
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
        ImageView Sync_Status, editButton;
        TextView name, user_group;

        public Holder(@NonNull View itemView) {
            super(itemView);
            Sync_Status = (ImageView) itemView.findViewById(R.id.imgSync);
            name = itemView.findViewById(R.id.user_name);
            user_group = itemView.findViewById(R.id.user_group);
            editButton = itemView.findViewById(R.id.editBtn);
        }
    }
}