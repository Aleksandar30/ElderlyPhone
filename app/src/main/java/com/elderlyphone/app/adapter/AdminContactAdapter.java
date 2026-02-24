package com.elderlyphone.app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.elderlyphone.app.R;
import com.elderlyphone.app.model.Contact;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** List adapter for the admin screen — each row shows a contact with a checkbox. */
public class AdminContactAdapter extends RecyclerView.Adapter<AdminContactAdapter.ViewHolder> {

    private final Context context;
    private final List<Contact> contacts;
    private final Set<String> selectedIds;

    public AdminContactAdapter(Context context, List<Contact> contacts,
                                Set<String> initialSelectedIds) {
        this.context     = context;
        this.contacts    = contacts;
        this.selectedIds = new HashSet<>(initialSelectedIds);
    }

    /** Returns the IDs of all currently-checked contacts. */
    public Set<String> getSelectedContactIds() {
        return new HashSet<>(selectedIds);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_admin_contact, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Contact contact = contacts.get(position);
        holder.nameText.setText(contact.getName());
        holder.phoneText.setText(contact.getPhoneNumber());
        holder.checkBox.setChecked(selectedIds.contains(contact.getId()));

        if (contact.getPhotoUri() != null) {
            Glide.with(context)
                    .load(contact.getPhotoUri())
                    .placeholder(R.drawable.ic_person_placeholder)
                    .error(R.drawable.ic_person_placeholder)
                    .circleCrop()
                    .into(holder.photoImage);
        } else {
            holder.photoImage.setImageResource(R.drawable.ic_person_placeholder);
        }

        View.OnClickListener toggle = v -> {
            String id = contact.getId();
            if (selectedIds.contains(id)) {
                selectedIds.remove(id);
                holder.checkBox.setChecked(false);
            } else {
                selectedIds.add(id);
                holder.checkBox.setChecked(true);
            }
        };

        holder.itemView.setOnClickListener(toggle);
        // Checkbox click is handled by the row listener; the checkbox itself is display-only
        holder.checkBox.setOnClickListener(toggle);
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView photoImage;
        final TextView  nameText;
        final TextView  phoneText;
        final CheckBox  checkBox;

        ViewHolder(View v) {
            super(v);
            photoImage = v.findViewById(R.id.contact_photo);
            nameText   = v.findViewById(R.id.contact_name);
            phoneText  = v.findViewById(R.id.contact_phone);
            checkBox   = v.findViewById(R.id.contact_checkbox);
        }
    }
}
